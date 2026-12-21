package com.sipeka.client.controller;

import com.sipeka.client.model.Identifiable;
import com.sipeka.client.service.CrudService;
import com.sipeka.client.util.AttendancePdfExporter;
import com.sipeka.client.util.ErrorHandler;
import com.sipeka.client.util.UiTheme;
import com.sipeka.client.util.ValidationException;
import com.sipeka.client.view.component.AbstractCrudTab;
import com.sipeka.client.view.component.CrudButtonBar;
import com.sipeka.client.worker.ApiTask;
import com.sipeka.client.worker.ApiWorker;

import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.JTable;
import javax.swing.SwingWorker;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Controller MVC generik untuk operasi CRUD asynchronous (SwingWorker / {@link ApiWorker}).
 * <p>
 * Mengelola seluruh komunikasi ke REST API ({@link CrudService}), validasi input form,
 * penanganan aksi tombol (Simpan, Ubah, Hapus, Bersihkan, Refresh), seleksi baris tabel,
 * serta fallback data sampel bila server API tidak terjangkau.
 *
 * @param <T> tipe model entitas
 * @param <V> tipe panel View
 */
public abstract class AbstractCrudController<T extends Identifiable, V extends AbstractCrudTab<T>> {
    private static final Logger LOGGER = Logger.getLogger(AbstractCrudController.class.getName());

    private final V view;
    private final CrudService<T> service;
    private final List<T> displayedItems = new ArrayList<>();
    private final List<T> displayedItemsView = Collections.unmodifiableList(displayedItems);
    private final List<T> cache = new ArrayList<>();
    private T selectedItem;
    private boolean sampleMode;

    protected AbstractCrudController(V view, CrudService<T> service) {
        this.view = Objects.requireNonNull(view, "view");
        this.service = Objects.requireNonNull(service, "service");
    }

    // ===== Siklus hidup Controller =====

    protected void setupEventHandlers() {
        CrudButtonBar bar = view.getButtonBar();
        bar.getBtnSimpan().addActionListener(e -> handleCreate());
        bar.getBtnUbah().addActionListener(e -> handleUpdate());
        bar.getBtnHapus().addActionListener(e -> handleDelete());
        bar.getBtnBersihkan().addActionListener(e -> resetForm());
        bar.getBtnRefresh().addActionListener(e -> reload("Data berhasil dimuat ulang."));
        view.getTable().getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                handleRowSelected();
            }
        });
    }

    protected void loadInitialData() {
        reload(null);
    }

    // ===== Operasi bisnis CRUD (via SwingWorker) =====

    /** Memuat ulang seluruh data dari endpoint REST API secara asynchronous. */
    public void reload(String successMessage) {
        view.setBusy(true, "Memuat data dari server...");
        ApiWorker.run(service::findAll,
                data -> onLoadSuccess(data, successMessage),
                this::onLoadFailure);
    }

    private void onLoadSuccess(List<T> data, String successMessage) {
        sampleMode = false;
        view.setBusy(false, null);
        replaceCache(data);
        String prefix = successMessage != null ? successMessage + " • " : "Terhubung ke server • ";
        view.showStatus(prefix + data.size() + " data dimuat.", UiTheme.SUCCESS);
        onDataLoaded();
    }

    private void onLoadFailure(Exception error) {
        view.setBusy(false, null);
        if (ErrorHandler.canUseSampleData(error)) {
            LOGGER.log(Level.INFO, "Server API tidak terjangkau ({0}), memakai data sampel.", service.getEndpoint());
            sampleMode = true;
            replaceCache(createSampleData());
            view.showStatus("Server API belum aktif — menampilkan data sampel (mode offline).", UiTheme.WARNING);
            onDataLoaded();
        } else {
            handleError(error);
        }
    }

    protected void handleCreate() {
        validateSafely().ifPresent(item -> runMutation(
                () -> {
                    service.create(item);
                    return null;
                },
                "Data berhasil disimpan.",
                () -> {
                    item.setId(nextLocalId());
                    cache.add(item);
                }));
    }

    protected void handleUpdate() {
        if (selectedItem == null) {
            view.showStatus("Pilih data pada tabel terlebih dahulu.", UiTheme.WARNING);
            return;
        }
        int id = selectedItem.getId();
        validateSafely().ifPresent(item -> {
            item.setId(id);
            submitUpdate(item, "Data berhasil diubah.");
        });
    }

    /** Mengirim PUT /api/{resource}/{id}; dipakai juga oleh aksi khusus seperti aktivasi akun. */
    protected void submitUpdate(T item, String successMessage) {
        runMutation(
                () -> {
                    service.update(item);
                    return null;
                },
                successMessage,
                () -> replaceInCache(item));
    }

    protected void handleDelete() {
        if (selectedItem == null) {
            view.showStatus("Pilih data pada tabel terlebih dahulu.", UiTheme.WARNING);
            return;
        }
        T target = selectedItem;
        if (!view.confirmDelete(String.valueOf(target), target.getId())) {
            return;
        }
        runMutation(
                () -> {
                    service.delete(target.getId());
                    return null;
                },
                "Data berhasil dihapus.",
                () -> cache.removeIf(item -> item.getId() == target.getId()));
    }

    private void runMutation(ApiTask<Void> task, String successMessage, Runnable offlineFallback) {
        view.setBusy(true, "Mengirim data ke server...");
        ApiWorker.run(task,
                ignored -> {
                    view.setBusy(false, null);
                    resetForm();
                    reload(successMessage);
                },
                error -> {
                    view.setBusy(false, null);
                    boolean useLocal = sampleMode
                            ? ErrorHandler.canUseSampleData(error)
                            : ErrorHandler.isServiceUnavailable(error);
                    if (useLocal) {
                        sampleMode = true;
                        offlineFallback.run();
                        replaceDisplayedItems(cache);
                        resetForm();
                        view.showStatus(successMessage + " (disimpan lokal — server offline)", UiTheme.WARNING);
                        onDataLoaded();
                    } else {
                        handleError(error);
                    }
                });
    }

    /** Memuat daftar referensi untuk JComboBox di background thread dengan fallback sampel. */
    protected <L> void loadLookup(ApiTask<List<L>> task, Supplier<List<L>> fallback, Consumer<List<L>> apply) {
        ApiWorker.run(task, apply, error -> {
            if (ErrorHandler.canUseSampleData(error)) {
                apply.accept(fallback.get());
            } else {
                handleError(error);
            }
        });
    }

    private Optional<T> validateSafely() {
        try {
            return Optional.of(validateAndBuildModel());
        } catch (ValidationException e) {
            view.showStatus(e.getMessage(), UiTheme.WARNING);
            view.showWarningDialog("Validasi Input", e.getMessage());
            return Optional.empty();
        }
    }

    private void handleRowSelected() {
        int modelRow = view.getSelectedModelRowIndex();
        if (modelRow < 0 || modelRow >= displayedItems.size()) {
            selectedItem = null;
            view.setEditMode(false);
            onSelectionChanged(null);
            return;
        }
        selectedItem = displayedItems.get(modelRow);
        view.fillForm(selectedItem);
        view.setEditMode(true);
        onSelectionChanged(selectedItem);
    }

    public void resetForm() {
        view.clearSelection();
        selectedItem = null;
        view.clearForm();
        view.setEditMode(false);
        onSelectionChanged(null);
    }

    protected void replaceDisplayedItems(List<T> source) {
        List<T> snapshot = new ArrayList<>(source);
        displayedItems.clear();
        displayedItems.addAll(snapshot);
        view.setTableData(snapshot);
    }

    protected void appendDisplayedItems(List<T> chunk) {
        displayedItems.addAll(chunk);
        view.appendTableData(chunk);
    }

    protected void clearDisplayedItems() {
        displayedItems.clear();
        view.clearTable();
    }

    protected void handleError(Exception error) {
        LOGGER.log(Level.WARNING, "Operasi API gagal pada " + service.getEndpoint(), error);
        String message = ErrorHandler.describe(error);
        view.showStatus(message, UiTheme.DANGER);
        view.showErrorDialog("Terjadi Kesalahan", message);
    }

    private void replaceCache(List<T> data) {
        cache.clear();
        cache.addAll(data);
        replaceDisplayedItems(cache);
    }

    private void replaceInCache(T updated) {
        for (int i = 0; i < cache.size(); i++) {
            if (cache.get(i).getId() == updated.getId()) {
                cache.set(i, updated);
                return;
            }
        }
    }

    private int nextLocalId() {
        return cache.stream().mapToInt(Identifiable::getId).max().orElse(0) + 1;
    }

    // ===== Helper validasi form =====

    protected static String requireText(String rawValue, JComponent field, String label) throws ValidationException {
        String trimmed = rawValue == null ? "" : rawValue.trim();
        if (trimmed.isEmpty()) {
            if (field != null) {
                field.requestFocusInWindow();
            }
            throw new ValidationException(label + " wajib diisi.");
        }
        return trimmed;
    }

    protected static <C> C requireSelection(C selected, JComponent field, String label) throws ValidationException {
        if (selected == null) {
            if (field != null) {
                field.requestFocusInWindow();
            }
            throw new ValidationException(label + " wajib dipilih.");
        }
        return selected;
    }

    // ===== Helper bersama pencarian & ekspor CSV/PDF (DRY) =====

    protected static boolean containsIgnoreCase(String value, String keyword) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(keyword);
    }

    protected static String nullToEmpty(String value) {
        return value == null ? "" : value;
    }

    protected static String csvCell(String value) {
        String safe = nullToEmpty(value);
        if (safe.contains(",") || safe.contains("\"") || safe.contains("\n") || safe.contains("\r")) {
            return "\"" + safe.replace("\"", "\"\"") + "\"";
        }
        return safe;
    }

    protected List<T> getVisibleItems() {
        JTable table = view.getTable();
        List<T> visible = new ArrayList<>(table.getRowCount());
        for (int viewRow = 0; viewRow < table.getRowCount(); viewRow++) {
            int modelRow = table.convertRowIndexToModel(viewRow);
            if (modelRow >= 0 && modelRow < displayedItems.size()) {
                visible.add(displayedItems.get(modelRow));
            }
        }
        return visible;
    }

    protected void runCsvExport(String dialogTitle,
                                String defaultFileName,
                                String emptyWarning,
                                String busyMessage,
                                String headerLine,
                                Function<T, String> rowMapper,
                                String entityLabel) {
        List<T> snapshot = new ArrayList<>(displayedItems);
        if (snapshot.isEmpty()) {
            view.showWarningDialog("Export CSV", emptyWarning);
            return;
        }
        Path targetPath = chooseTargetFile(dialogTitle, "csv", "CSV Files (*.csv)", defaultFileName);
        if (targetPath == null) {
            return;
        }

        view.setBusy(true, busyMessage);
        new SwingWorker<Integer, Void>() {
            @Override
            protected Integer doInBackground() throws IOException {
                try (BufferedWriter writer = Files.newBufferedWriter(targetPath, StandardCharsets.UTF_8)) {
                    writer.write("\uFEFFsep=,");
                    writer.newLine();
                    writer.write(headerLine);
                    writer.newLine();
                    for (T item : snapshot) {
                        writer.write(rowMapper.apply(item));
                        writer.newLine();
                    }
                }
                return snapshot.size();
            }

            @Override
            protected void done() {
                view.setBusy(false, null);
                try {
                    int count = get();
                    view.showStatus("Berhasil mengekspor " + count + " " + entityLabel + " ke " + targetPath.getFileName(),
                            UiTheme.SUCCESS);
                    JOptionPane.showMessageDialog(view,
                            "Berhasil mengekspor " + count + " data " + entityLabel + " ke:\n" + targetPath,
                            "Export CSV Berhasil", JOptionPane.INFORMATION_MESSAGE);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    handleError(e);
                } catch (ExecutionException e) {
                    handleError(e.getCause() instanceof Exception cause ? cause : e);
                }
            }
        }.execute();
    }

    protected void runPdfAttendanceExport(String dialogTitle,
                                          String defaultFileName,
                                          List<T> items,
                                          String pdfSubtitle,
                                          String filterInfo,
                                          String[] headers,
                                          float[] widths,
                                          BiFunction<Integer, T, String[]> rowMapper,
                                          String busyMessage,
                                          String entityLabel) {
        Path targetPath = chooseTargetFile(dialogTitle, "pdf", "PDF Files (*.pdf)", defaultFileName);
        if (targetPath == null) {
            return;
        }
        List<String[]> rows = new ArrayList<>(items.size());
        for (int i = 0; i < items.size(); i++) {
            rows.add(rowMapper.apply(i + 1, items.get(i)));
        }

        view.setBusy(true, busyMessage);
        new SwingWorker<Integer, Void>() {
            @Override
            protected Integer doInBackground() throws Exception {
                AttendancePdfExporter.export(targetPath, pdfSubtitle, filterInfo, headers, widths, rows);
                return rows.size();
            }

            @Override
            protected void done() {
                view.setBusy(false, null);
                try {
                    int count = get();
                    view.showStatus("Berhasil mengekspor PDF absensi " + count + " " + entityLabel + " ke " + targetPath.getFileName(),
                            UiTheme.SUCCESS);
                    JOptionPane.showMessageDialog(view,
                            "Berhasil mengekspor PDF absensi (" + count + " " + entityLabel + ") ke:\n" + targetPath,
                            "Export PDF Berhasil", JOptionPane.INFORMATION_MESSAGE);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    handleError(e);
                } catch (ExecutionException e) {
                    handleError(e.getCause() instanceof Exception cause ? cause : e);
                }
            }
        }.execute();
    }

    private Path chooseTargetFile(String dialogTitle, String extension, String description, String defaultFileName) {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle(dialogTitle);
        chooser.setFileFilter(new FileNameExtensionFilter(description, extension));
        chooser.setSelectedFile(new File(defaultFileName));
        if (chooser.showSaveDialog(view) != JFileChooser.APPROVE_OPTION) {
            return null;
        }
        File selected = chooser.getSelectedFile();
        String suffix = "." + extension.toLowerCase(Locale.ROOT);
        return selected.getName().toLowerCase(Locale.ROOT).endsWith(suffix)
                ? selected.toPath()
                : Path.of(selected.getAbsolutePath() + suffix);
    }

    // ===== Hook untuk subclass Controller =====

    protected abstract T validateAndBuildModel() throws ValidationException;

    protected abstract List<T> createSampleData();

    protected void onDataLoaded() {
        // Default: tidak ada aksi tambahan
    }

    protected void onSelectionChanged(T item) {
        // Default: tidak ada aksi tambahan
    }

    // ===== Getter =====

    public V getView() {
        return view;
    }

    protected CrudService<T> getService() {
        return service;
    }

    protected List<T> getDisplayedItems() {
        return displayedItemsView;
    }

    protected List<T> getCache() {
        return new ArrayList<>(cache);
    }

    protected T getSelectedItem() {
        return selectedItem;
    }

    protected boolean isSampleMode() {
        return sampleMode;
    }
}
