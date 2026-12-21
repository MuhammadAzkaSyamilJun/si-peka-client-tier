package com.sipeka.client.controller;

import com.sipeka.client.model.CabangGame;
import com.sipeka.client.model.PengaturanTurnamen;
import com.sipeka.client.model.Tim;
import com.sipeka.client.service.CrudService;
import com.sipeka.client.service.SampleData;
import com.sipeka.client.util.AttendancePdfExporter;
import com.sipeka.client.util.Session;
import com.sipeka.client.util.UiTheme;
import com.sipeka.client.util.ValidationException;
import com.sipeka.client.view.component.SimpleDocumentListener;
import com.sipeka.client.view.master.TimTab;
import com.sipeka.client.worker.ApiWorker;

import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.JTable;
import javax.swing.RowFilter;
import javax.swing.SwingWorker;
import javax.swing.Timer;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.TableModel;
import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.ExecutionException;
import java.util.regex.Pattern;

/**
 * Controller MVC untuk sub-modul Data Tim (/api/tim):
 * menangani pendaftaran tim baru (status awal BELUM_LUNAS), perubahan/penghapusan data tim,
 * pemuatan daftar Cabang Game (/api/cabang-game), serta filter per cabang & pencarian.
 */
public final class TimController extends AbstractCrudController<Tim, TimTab> {
    private static final String ENDPOINT = "/tim";
    private static final String CABANG_ENDPOINT = "/cabang-game";
    private static final String PENGATURAN_ENDPOINT = "/pengaturan";
    private static final Pattern PHONE_PATTERN = Pattern.compile("^(\\+62|0)[0-9]{8,13}$");

    private final CrudService<CabangGame> cabangService;
    private final CrudService<PengaturanTurnamen> pengaturanService;
    private final Timer searchDebounce;
    private int searchGeneration;
    private boolean serverSearchActive;

    public TimController(TimTab view) {
        this(view,
                new CrudService<>(ENDPOINT, Tim.class),
                new CrudService<>(CABANG_ENDPOINT, CabangGame.class),
                new CrudService<>(PENGATURAN_ENDPOINT, PengaturanTurnamen.class));
    }

    public TimController(TimTab view, CrudService<Tim> timService, CrudService<CabangGame> cabangService) {
        this(view, timService, cabangService, new CrudService<>(PENGATURAN_ENDPOINT, PengaturanTurnamen.class));
    }

    public TimController(TimTab view, CrudService<Tim> timService,
                         CrudService<CabangGame> cabangService,
                         CrudService<PengaturanTurnamen> pengaturanService) {
        super(view, timService);
        this.cabangService = Objects.requireNonNull(cabangService, "cabangService");
        this.pengaturanService = Objects.requireNonNull(pengaturanService, "pengaturanService");
        this.searchDebounce = new Timer(300, e -> searchTimOnServer());
        this.searchDebounce.setRepeats(false);
        setupEventHandlers();
        loadInitialData();
    }

    @Override
    protected void setupEventHandlers() {
        super.setupEventHandlers();
        TimTab view = getView();
        view.getCmbFilterCabang().addActionListener(e -> applyFilters());
        view.getCmbFilterTurnamen().addActionListener(e -> applyFilters());
        view.getTxtCari().getDocument().addDocumentListener((SimpleDocumentListener) e -> {
            applyFilters();
            searchDebounce.restart();
        });
        view.getItemExportPdf().addActionListener(e -> exportPdfAbsensi());
        view.getItemExportCsv().addActionListener(e -> exportCsv());
    }

    @Override
    protected void loadInitialData() {
        super.loadInitialData();
        refreshCabang();
        refreshTurnamen();
    }

    // ===== Method bisnis =====

    /** Memuat ulang daftar cabang game untuk combo form & filter secara asynchronous. */
    public void refreshCabang() {
        loadLookup(cabangService::findAll, SampleData::cabangGames, getView()::setCabangOptions);
    }

    /** Memuat ulang daftar turnamen/kompetisi secara read-only untuk filter tabel. */
    public void refreshTurnamen() {
        loadLookup(pengaturanService::findAll, TimController::sampleTurnamen, getView()::setTurnamenOptions);
    }

    private static List<PengaturanTurnamen> sampleTurnamen() {
        return List.of(
                new PengaturanTurnamen(1, 1, "MLBB", "Polindra Esports League S1 (MLBB)", 1, 0, 0, 3, 5, 4, "127.0.0.1", 3000),
                new PengaturanTurnamen(2, 2, "VAL", "Polindra Valorant Cup 2026", 3, 1, 0, 1, 3, 4, "127.0.0.1", 3000)
        );
    }

    @Override
    protected Tim validateAndBuildModel() throws ValidationException {
        TimTab view = getView();
        CabangGame cabang = requireSelection(view.getSelectedCabang(), view.getCmbCabang(), "Cabang Game");
        String namaTim = requireText(view.getNamaTimInput(), view.getTxtNamaTim(), "Nama Tim");
        String tag = requireText(view.getTagInput(), view.getTxtTag(), "Tag").toUpperCase(Locale.ROOT);
        String kapten = requireText(view.getKaptenInput(), view.getTxtKapten(), "Kapten");
        String kontak = requireText(view.getKontakInput(), view.getTxtKontak(), "Kontak")
                .replaceAll("[\\s-]+", "");
        if (!PHONE_PATTERN.matcher(kontak).matches()) {
            view.getTxtKontak().requestFocusInWindow();
            throw new ValidationException("Kontak harus nomor HP valid (08xx / +62xx, 10-15 digit).");
        }

        Tim tim = new Tim();
        tim.setIdCabang(cabang.getId());
        tim.setNamaCabang(cabang.getSingkatan());
        tim.setNamaTim(namaTim);
        tim.setTag(tag);
        tim.setNamaKapten(kapten);
        tim.setKontak(kontak);

        // Status bayar & kelayakan tanding dikelola oleh modul Validasi Pembayaran
        Tim selected = getSelectedItem();
        tim.setStatusBayar(selected != null && selected.getStatusBayar() != null
                ? selected.getStatusBayar()
                : Tim.STATUS_BELUM_LUNAS);
        tim.setActive(selected != null && selected.getActive() != null
                ? selected.getActive()
                : Boolean.FALSE);
        return tim;
    }

    @Override
    protected List<Tim> createSampleData() {
        return SampleData.tims();
    }

    @Override
    protected void onDataLoaded() {
        CabangGame filter = getView().getSelectedFilterCabang();
        PengaturanTurnamen turnamenFilter = getView().getSelectedFilterTurnamen();
        if ((filter != null && filter.getId() != 0)
                || (turnamenFilter != null && turnamenFilter.getId() != 0)
                || !getView().getSearchKeyword().isEmpty()) {
            applyFilters();
        }
    }

    private void applyFilters() {
        TimTab view = getView();
        CabangGame filter = view.getSelectedFilterCabang();
        int idCabang = filter != null ? filter.getId() : 0;
        PengaturanTurnamen turnamen = view.getSelectedFilterTurnamen();
        int turnamenGameId = (turnamen != null && turnamen.getId() != 0) ? turnamen.getIdGame() : 0;
        String keyword = view.getSearchKeyword().toLowerCase(Locale.ROOT);
        List<Tim> items = getDisplayedItems();

        view.applyRowFilter(new RowFilter<>() {
            @Override
            public boolean include(Entry<? extends TableModel, ? extends Integer> entry) {
                int index = entry.getIdentifier();
                if (index < 0 || index >= items.size()) {
                    return false;
                }
                Tim tim = items.get(index);
                boolean cabangMatch = idCabang == 0 || tim.getIdCabang() == idCabang;
                boolean turnamenMatch = turnamenGameId == 0 || tim.getIdCabang() == turnamenGameId;
                boolean keywordMatch = keyword.isEmpty()
                        || contains(tim.getNamaTim(), keyword)
                        || contains(tim.getTag(), keyword)
                        || contains(tim.getNamaKapten(), keyword);
                return cabangMatch && turnamenMatch && keywordMatch;
            }
        });
        if (view.getVisibleRowCount() == 0 && !keyword.isEmpty()) {
            view.showStatus("Tim tidak ditemukan untuk kata kunci \"" + view.getSearchKeyword() + "\".",
                    UiTheme.WARNING);
        } else {
            view.showStatus("Menampilkan " + view.getVisibleRowCount() + " dari " + items.size() + " tim.",
                    UiTheme.TEXT_MUTED);
        }
    }

    private void searchTimOnServer() {
        String keyword = getView().getSearchKeyword();
        if (Session.isOfflineMode()) {
            return;
        }
        if (keyword.isBlank()) {
            if (serverSearchActive) {
                serverSearchActive = false;
                reload(null);
            }
            return;
        }
        final int generation = ++searchGeneration;
        ApiWorker.run(
                () -> getService().search(keyword),
                results -> {
                    if (generation != searchGeneration || !keyword.equals(getView().getSearchKeyword())) {
                        return;
                    }
                    serverSearchActive = true;
                    replaceDisplayedItems(results);
                    applyFilters();
                },
                error -> {
                    // Tetap pertahankan hasil filter lokal jika pencarian server gagal
                });
    }

    private static boolean contains(String value, String keyword) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(keyword);
    }

    private void exportCsv() {
        List<Tim> snapshot = new ArrayList<>(getDisplayedItems());
        if (snapshot.isEmpty()) {
            getView().showWarningDialog("Export CSV", "Tidak ada data tim untuk diekspor.");
            return;
        }
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Simpan Laporan Data Tim (CSV)");
        chooser.setFileFilter(new FileNameExtensionFilter("CSV Files (*.csv)", "csv"));
        chooser.setSelectedFile(new File("laporan-tim.csv"));
        if (chooser.showSaveDialog(getView()) != JFileChooser.APPROVE_OPTION) {
            return;
        }

        File selected = chooser.getSelectedFile();
        Path targetPath = selected.getName().toLowerCase(Locale.ROOT).endsWith(".csv")
                ? selected.toPath()
                : Path.of(selected.getAbsolutePath() + ".csv");

        getView().setBusy(true, "Mengekspor data tim ke CSV...");
        new SwingWorker<Integer, Void>() {
            @Override
            protected Integer doInBackground() throws IOException {
                try (BufferedWriter writer = Files.newBufferedWriter(targetPath, StandardCharsets.UTF_8)) {
                    writer.write("\uFEFFsep=,");
                    writer.newLine();
                    writer.write("ID,Cabang,Nama Tim,Tag,Kapten,Kontak,Status Bayar,Kelayakan Tanding");
                    writer.newLine();
                    for (Tim tim : snapshot) {
                        writer.write(String.join(",",
                                csvCell(String.valueOf(tim.getId())),
                                csvCell(tim.getNamaCabang()),
                                csvCell(tim.getNamaTim()),
                                csvCell(tim.getTag()),
                                csvCell(tim.getNamaKapten()),
                                csvCell(tim.getKontak()),
                                csvCell(tim.getStatusBayar()),
                                csvCell(tim.isLayakTanding() ? "LAYAK TANDING" : "BELUM LAYAK")));
                        writer.newLine();
                    }
                }
                return snapshot.size();
            }

            @Override
            protected void done() {
                getView().setBusy(false, null);
                try {
                    int count = get();
                    getView().showStatus("Berhasil mengekspor " + count + " tim ke " + targetPath.getFileName(),
                            UiTheme.SUCCESS);
                    JOptionPane.showMessageDialog(getView(),
                            "Berhasil mengekspor " + count + " data tim ke:\n" + targetPath,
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

    private void exportPdfAbsensi() {
        TimTab view = getView();
        List<Tim> allItems = getDisplayedItems();
        JTable table = view.getTable();
        List<Tim> visibleItems = new ArrayList<>(table.getRowCount());
        for (int viewRow = 0; viewRow < table.getRowCount(); viewRow++) {
            int modelRow = table.convertRowIndexToModel(viewRow);
            if (modelRow >= 0 && modelRow < allItems.size()) {
                visibleItems.add(allItems.get(modelRow));
            }
        }
        if (visibleItems.isEmpty()) {
            view.showWarningDialog("Export PDF Absensi", "Tidak ada data tim yang tampil untuk diekspor.");
            return;
        }

        CabangGame cabangFilter = view.getSelectedFilterCabang();
        PengaturanTurnamen turnamenFilter = view.getSelectedFilterTurnamen();
        boolean allCabang = cabangFilter == null || cabangFilter.getId() == 0;
        boolean allTurnamen = turnamenFilter == null || turnamenFilter.getId() == 0;
        if (allCabang && allTurnamen) {
            int confirm = JOptionPane.showConfirmDialog(view,
                    "Filter saat ini menampilkan semua game/turnamen. Tetap lanjutkan export seluruh data?",
                    "Konfirmasi Export PDF", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
            if (confirm != JOptionPane.YES_OPTION) {
                return;
            }
        }

        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Simpan Daftar Hadir Tim (PDF)");
        chooser.setFileFilter(new FileNameExtensionFilter("PDF Files (*.pdf)", "pdf"));
        chooser.setSelectedFile(new File("absensi-tim.pdf"));
        if (chooser.showSaveDialog(view) != JFileChooser.APPROVE_OPTION) {
            return;
        }

        File selected = chooser.getSelectedFile();
        Path targetPath = selected.getName().toLowerCase(Locale.ROOT).endsWith(".pdf")
                ? selected.toPath()
                : Path.of(selected.getAbsolutePath() + ".pdf");

        String cabangLabel = !allCabang
                ? cabangFilter.toString()
                : (!allTurnamen && turnamenFilter.getSingkatanGame() != null && !turnamenFilter.getSingkatanGame().isBlank()
                        ? turnamenFilter.getSingkatanGame()
                        : "Semua Cabang");
        String turnamenLabel = !allTurnamen ? turnamenFilter.toString() : "Semua Turnamen";
        String filterInfo = "Cabang: " + cabangLabel + "  |  Turnamen: " + turnamenLabel;

        visibleItems.sort(Comparator
                .comparing((Tim t) -> nullToEmpty(t.getNamaCabang()), String.CASE_INSENSITIVE_ORDER)
                .thenComparing(t -> nullToEmpty(t.getNamaTim()), String.CASE_INSENSITIVE_ORDER));

        List<String[]> rows = new ArrayList<>(visibleItems.size());
        for (int i = 0; i < visibleItems.size(); i++) {
            Tim tim = visibleItems.get(i);
            rows.add(new String[]{
                    String.valueOf(i + 1),
                    nullToEmpty(tim.getNamaTim()),
                    nullToEmpty(tim.getTag()),
                    nullToEmpty(tim.getNamaKapten()),
                    nullToEmpty(tim.getKontak()),
                    nullToEmpty(tim.getStatusBayar()),
                    ""
            });
        }

        String[] headers = {"No", "Nama Tim", "Tag", "Kapten", "Kontak", "Status Bayar", "Tanda Tangan / Paraf"};
        float[] widths = {7f, 19f, 8f, 15f, 14f, 12f, 25f};

        view.setBusy(true, "Membuat PDF absensi tim...");
        new SwingWorker<Integer, Void>() {
            @Override
            protected Integer doInBackground() throws Exception {
                AttendancePdfExporter.export(targetPath, "Daftar Hadir Per Tim", filterInfo, headers, widths, rows);
                return rows.size();
            }

            @Override
            protected void done() {
                view.setBusy(false, null);
                try {
                    int count = get();
                    view.showStatus("Berhasil mengekspor PDF absensi " + count + " tim ke " + targetPath.getFileName(),
                            UiTheme.SUCCESS);
                    JOptionPane.showMessageDialog(view,
                            "Berhasil mengekspor PDF absensi (" + count + " tim) ke:\n" + targetPath,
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

    private static String nullToEmpty(String value) {
        return value == null ? "" : value;
    }

    private static String csvCell(String value) {
        String safe = value == null ? "" : value;
        if (safe.contains(",") || safe.contains("\"") || safe.contains("\n") || safe.contains("\r")) {
            return "\"" + safe.replace("\"", "\"\"") + "\"";
        }
        return safe;
    }
}
