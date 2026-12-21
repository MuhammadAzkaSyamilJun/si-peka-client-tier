package com.sipeka.client.controller;

import com.sipeka.client.api.RealtimeClient;
import com.sipeka.client.model.CabangGame;
import com.sipeka.client.model.PengaturanTurnamen;
import com.sipeka.client.report.kompetisi.PdfReportExporter;
import com.sipeka.client.report.kompetisi.PengaturanTurnamenReportBuilder;
import com.sipeka.client.report.kompetisi.ReportDocument;
import com.sipeka.client.report.kompetisi.ReportDocumentBuilder;
import com.sipeka.client.report.kompetisi.ReportExporter;
import com.sipeka.client.service.CrudService;
import com.sipeka.client.service.SampleData;
import com.sipeka.client.util.ErrorHandler;
import com.sipeka.client.util.Session;
import com.sipeka.client.util.UiTheme;
import com.sipeka.client.util.ValidationException;
import com.sipeka.client.view.PengaturanPanel;
import com.sipeka.client.worker.ApiWorker;

import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.io.File;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Controller MVC untuk Modul 4 — Pengaturan Turnamen &amp; WebSocket (/api/pengaturan):
 * mengelola pemuatan data pengaturan &amp; cabang game (/api/cabang-game), seleksi tabel,
 * mode tambah baru / ubah / hapus, validasi input, ekspor PDF, dan eksekusi via {@link ApiWorker}.
 */
public final class PengaturanController {
    private static final Logger LOGGER = Logger.getLogger(PengaturanController.class.getName());
    private static final String ENDPOINT = "/pengaturan";
    private static final String CABANG_ENDPOINT = "/cabang-game";
    private static final DateTimeFormatter FILE_DATE_FMT = DateTimeFormatter.BASIC_ISO_DATE;

    private static final int REALTIME_DEBOUNCE_MS = 400;

    private final PengaturanPanel view;
    private final CrudService<PengaturanTurnamen> service;
    private final CrudService<CabangGame> cabangService;
    private final ReportExporter reportExporter;
    private final ReportDocumentBuilder<PengaturanTurnamenReportBuilder.Input> reportBuilder =
            new PengaturanTurnamenReportBuilder();
    private final List<PengaturanTurnamen> entries = new ArrayList<>();
    private final Timer realtimeDebounceTimer;
    private RealtimeClient realtimeClient;
    private int selectedRowIndex = -1;
    private boolean loading;
    private boolean reloadPending;
    private boolean pendingPreserveForm = true;
    private long lastReloadInitiatedMs;
    private boolean sampleMode;

    public PengaturanController(PengaturanPanel view) {
        this(view,
                new CrudService<>(ENDPOINT, PengaturanTurnamen.class),
                new CrudService<>(CABANG_ENDPOINT, CabangGame.class),
                new PdfReportExporter());
    }

    public PengaturanController(PengaturanPanel view,
                                CrudService<PengaturanTurnamen> service,
                                CrudService<CabangGame> cabangService) {
        this(view, service, cabangService, new PdfReportExporter());
    }

    public PengaturanController(PengaturanPanel view,
                                CrudService<PengaturanTurnamen> service,
                                CrudService<CabangGame> cabangService,
                                ReportExporter reportExporter) {
        this.view = Objects.requireNonNull(view, "view");
        this.service = Objects.requireNonNull(service, "service");
        this.cabangService = Objects.requireNonNull(cabangService, "cabangService");
        this.reportExporter = Objects.requireNonNull(reportExporter, "reportExporter");
        this.realtimeDebounceTimer = new Timer(REALTIME_DEBOUNCE_MS, e -> executeDebouncedRealtimeReload());
        this.realtimeDebounceTimer.setRepeats(false);
        setupEventHandlers();
        loadInitialData();
        startRealtimeListener();
    }

    private void startRealtimeListener() {
        if (Session.isOfflineMode()) {
            return;
        }
        realtimeClient = new RealtimeClient(this::handleRealtimeEvent);
        realtimeClient.start();
    }

    public void stopRealtimeListener() {
        realtimeDebounceTimer.stop();
        if (realtimeClient != null) {
            realtimeClient.stop();
            realtimeClient = null;
        }
    }

    /** Menerima event WebSocket real-time dengan debounce agar tidak memicu spam API. */
    public void handleRealtimeEvent(String event) {
        if (!isRealtimeRelevantEvent(event)) {
            return;
        }
        Runnable schedule = () -> {
            if (System.currentTimeMillis() - lastReloadInitiatedMs < 150 && !loading) {
                return;
            }
            realtimeDebounceTimer.restart();
        };
        if (SwingUtilities.isEventDispatchThread()) {
            schedule.run();
        } else {
            SwingUtilities.invokeLater(schedule);
        }
    }

    private void executeDebouncedRealtimeReload() {
        reload(null, true);
    }

    private static boolean isRealtimeRelevantEvent(String event) {
        if (event == null || event.isBlank()) {
            return false;
        }
        String lower = event.toLowerCase(Locale.ROOT);
        return lower.contains("pengaturan")
                || lower.contains("turnamen")
                || lower.contains("cabang")
                || lower.contains("game")
                || lower.contains("update")
                || lower.contains("refresh")
                || lower.contains("sync")
                || lower.contains("broadcast");
    }

    private void setupEventHandlers() {
        view.onRefresh(this::reloadAll);
        view.onExportPdf(this::handleExportPdf);
        view.onSave(this::handleSave);
        view.onReset(this::enterCreateMode);
        view.onDelete(this::handleDelete);
        view.onRowSelected(this::populateFormFromSelectedRow);
        view.onGameChanged(this::handleGameChanged);
        view.onFormatTurnamenChanged(view::applyFormatFieldState);
    }

    private void handleGameChanged() {
        // Saat menyunting turnamen lama, jangan timpa format yang sudah tersimpan
        if (view.isEditMode()) {
            return;
        }
        CabangGame game = view.getSelectedGame();
        if (game != null) {
            view.applyGamePreset(PengaturanTurnamen.presetForGame(game.getSingkatan()));
        }
    }

    private void loadInitialData() {
        reloadAll();
    }

    /** Memuat ulang daftar cabang game dan pengaturan turnamen dari server. */
    public void reloadAll() {
        view.clearFormDirty();
        refreshCabangGames();
        reload(null, false);
    }

    /** Memuat ulang daftar pengaturan turnamen (aman terhadap draf form saat event real-time). */
    public void reload() {
        reload(null, true);
    }

    public void reload(String successMessage) {
        reload(successMessage, false);
    }

    public void reload(String successMessage, boolean preserveFormIfEditing) {
        if (loading) {
            reloadPending = true;
            pendingPreserveForm = pendingPreserveForm && preserveFormIfEditing;
            return;
        }
        loading = true;
        lastReloadInitiatedMs = System.currentTimeMillis();
        view.setRefreshEnabled(false);
        view.setStatus("Memuat pengaturan turnamen secara asynchronous (SwingWorker)...", UiTheme.TEXT_MUTED);

        ApiWorker.run(service::findAll,
                rows -> {
                    loading = false;
                    sampleMode = false;
                    boolean formPreserved = applyRows(rows, preserveFormIfEditing);
                    String statusText;
                    if (successMessage != null) {
                        statusText = "● " + successMessage;
                    } else if (formPreserved) {
                        statusText = "● Tabel diperbarui real-time (draf form Anda dipertahankan)";
                    } else {
                        statusText = "● Terhubung ke server (" + service.getEndpoint() + ")";
                    }
                    view.setStatus(statusText, UiTheme.SUCCESS);
                    view.setRefreshEnabled(true);
                    drainPendingReload();
                },
                error -> {
                    loading = false;
                    view.setRefreshEnabled(true);
                    LOGGER.log(Level.WARNING, "Gagal memuat pengaturan dari API", error);
                    if (ErrorHandler.canUseSampleData(error)) {
                        sampleMode = true;
                        applyRows(sampleEntries(), preserveFormIfEditing);
                        view.setStatus("● Server API belum aktif — menampilkan data sampel (mode offline)", UiTheme.WARNING);
                    } else {
                        view.setStatus(ErrorHandler.describe(error), UiTheme.DANGER);
                    }
                    drainPendingReload();
                });
    }

    private void drainPendingReload() {
        if (reloadPending) {
            boolean preserve = pendingPreserveForm;
            reloadPending = false;
            pendingPreserveForm = true;
            reload(null, preserve);
        }
    }

    /** Memuat daftar cabang game dari GET /api/cabang-game ke JComboBox via SwingWorker. */
    public void refreshCabangGames() {
        ApiWorker.run(cabangService::findAll,
                games -> {
                    view.setGameOptions(mergeStandardGames(games));
                    syncSelectedGameInForm();
                },
                error -> {
                    LOGGER.log(Level.WARNING, "Gagal memuat cabang game dari API", error);
                    if (ErrorHandler.canUseSampleData(error)) {
                        view.setGameOptions(mergeStandardGames(SampleData.cabangGames()));
                        syncSelectedGameInForm();
                    } else {
                        view.setStatus(ErrorHandler.describe(error), UiTheme.DANGER);
                    }
                });
    }

    private static List<CabangGame> mergeStandardGames(List<CabangGame> fetched) {
        Map<String, CabangGame> byCode = new LinkedHashMap<>();
        int maxId = 0;
        if (fetched != null) {
            for (CabangGame g : fetched) {
                if (g == null) {
                    continue;
                }
                maxId = Math.max(maxId, g.getId());
                String code = g.getSingkatan() != null ? g.getSingkatan().trim().toUpperCase(Locale.ROOT) : "";
                if (!code.isEmpty()) {
                    byCode.putIfAbsent(code, g);
                }
            }
        }
        List<CabangGame> standards = List.of(
                new CabangGame(1, "Mobile Legends: Bang Bang", "MLBB", 5, new BigDecimal("150000")),
                new CabangGame(2, "Valorant", "VAL", 5, new BigDecimal("200000")),
                new CabangGame(4, "PUBG Mobile", "PUBGM", 4, new BigDecimal("150000")),
                new CabangGame(5, "Free Fire", "FF", 4, new BigDecimal("100000")),
                new CabangGame(3, "eFootball", "EFB", 1, new BigDecimal("50000"))
        );
        List<CabangGame> ordered = new ArrayList<>();
        for (CabangGame std : standards) {
            String code = std.getSingkatan().toUpperCase(Locale.ROOT);
            CabangGame existing = byCode.remove(code);
            if (existing != null) {
                ordered.add(existing);
            } else {
                int fallbackId = std.getId() <= maxId ? ++maxId : std.getId();
                maxId = Math.max(maxId, fallbackId);
                ordered.add(new CabangGame(fallbackId, std.getNamaGame(), std.getSingkatan(),
                        std.getUkuranTimInti(), std.getBiayaRegistrasi()));
            }
        }
        ordered.addAll(byCode.values());
        return ordered;
    }

    private void handleExportPdf() {
        String defaultName = "SI-PEKA_Laporan_Pengaturan_Turnamen_"
                + LocalDate.now().format(FILE_DATE_FMT) + ".pdf";
        File targetFile = view.promptSavePdfFile(defaultName).orElse(null);
        if (targetFile == null) {
            return;
        }

        List<PengaturanTurnamen> snapshot = entries.stream().map(PengaturanTurnamen::new).toList();
        String printedBy = resolvePrintedBy();
        String role = resolveUserRole();
        String filterInfo = sampleMode ? "Data Sampel (Mode Offline)" : "Semua Konfigurasi Turnamen Aktif";

        view.setExportPdfEnabled(false);
        view.setStatus("Menyiapkan Laporan Pengaturan Turnamen (PDF)...", UiTheme.TEXT_MUTED);

        ApiWorker.run(() -> {
                    ReportDocument doc = reportBuilder.build(new PengaturanTurnamenReportBuilder.Input(
                            snapshot, printedBy, role, filterInfo));
                    reportExporter.export(doc, targetFile.toPath());
                    return targetFile;
                },
                savedFile -> {
                    view.setExportPdfEnabled(true);
                    view.setStatus("● Laporan PDF Pengaturan tersimpan (" + savedFile.getName() + ")", UiTheme.SUCCESS);
                    view.showPdfExportSuccessDialog(savedFile);
                },
                error -> {
                    view.setExportPdfEnabled(true);
                    LOGGER.log(Level.WARNING, "Gagal membuat laporan PDF pengaturan", error);
                    String msg = ErrorHandler.describe(error);
                    view.setStatus(msg, UiTheme.DANGER);
                    view.showErrorDialog("Gagal Export PDF", msg);
                });
    }

    private static String resolvePrintedBy() {
        if (Session.getNama() != null && !Session.getNama().isBlank()) {
            return Session.getNama();
        }
        if (Session.getUsername() != null && !Session.getUsername().isBlank()) {
            return Session.getUsername();
        }
        return "Panitia SI-PEKA";
    }

    private static String resolveUserRole() {
        return Session.getRole() != null && !Session.getRole().isBlank() ? Session.getRole() : "Admin";
    }

    private void enterCreateMode() {
        selectedRowIndex = -1;
        view.clearFormForCreate();
        view.setStatus("Mode Tambah Baru — isi detail turnamen lalu klik Simpan Baru.", UiTheme.TEXT_MUTED);
    }

    private void handleSave() {
        boolean isUpdate = selectedRowIndex >= 0 && selectedRowIndex < entries.size();
        int row = selectedRowIndex;
        PengaturanTurnamen existing = isUpdate ? entries.get(row) : null;

        PengaturanTurnamen payload;
        try {
            payload = validateAndBuildModel(existing);
        } catch (ValidationException e) {
            view.setStatus(e.getMessage(), UiTheme.WARNING);
            view.showWarningDialog("Validasi", e.getMessage());
            return;
        }

        view.setSimpanEnabled(false);
        if (isUpdate) {
            ApiWorker.run(() -> {
                        service.update(payload);
                        return null;
                    },
                    ignored -> {
                        view.setSimpanEnabled(true);
                        view.clearFormDirty();
                        String msg = "Pengaturan '" + payload.getNamaTurnamen() + "' berhasil diperbarui.";
                        reload(msg, false);
                        view.showInfoDialog("Pengaturan Turnamen", msg);
                    },
                    error -> handleMutationFailure(
                            error,
                            "Gagal Menyimpan",
                            "Gagal menyimpan pengaturan #" + existing.getId(),
                            () -> {
                                applyLocalUpdate(row, existing, payload);
                                view.setStatus("● Pengaturan '" + payload.getNamaTurnamen()
                                        + "' diperbarui lokal (mode offline).", UiTheme.WARNING);
                            }));
        } else {
            ApiWorker.run(() -> {
                        service.create(payload);
                        return null;
                    },
                    ignored -> {
                        view.setSimpanEnabled(true);
                        view.clearFormDirty();
                        String msg = "Turnamen '" + payload.getNamaTurnamen() + "' berhasil ditambahkan.";
                        reload(msg, false);
                        view.showInfoDialog("Pengaturan Turnamen", msg);
                    },
                    error -> handleMutationFailure(
                            error,
                            "Gagal Menambahkan",
                            "Gagal menambah pengaturan baru",
                            () -> {
                                payload.setId(nextLocalId());
                                entries.add(payload);
                                view.setPengaturanList(entries);
                                enterCreateMode();
                                view.setStatus("● Turnamen '" + payload.getNamaTurnamen()
                                        + "' ditambahkan lokal (mode offline).", UiTheme.WARNING);
                            }));
        }
    }

    private void handleDelete() {
        if (selectedRowIndex < 0 || selectedRowIndex >= entries.size()) {
            view.showWarningDialog("Peringatan", "Pilih baris pengaturan turnamen yang akan dihapus terlebih dahulu.");
            return;
        }
        int row = selectedRowIndex;
        PengaturanTurnamen target = entries.get(row);
        if (!view.confirmDelete(target)) {
            return;
        }

        view.setSimpanEnabled(false);
        ApiWorker.run(() -> {
                    service.delete(target.getId());
                    return null;
                },
                ignored -> {
                    view.setSimpanEnabled(true);
                    view.clearFormDirty();
                    String msg = "Pengaturan '" + target.getNamaTurnamen() + "' berhasil dihapus.";
                    selectedRowIndex = -1;
                    reload(msg, false);
                    view.showInfoDialog("Pengaturan Turnamen", msg);
                },
                error -> handleMutationFailure(
                        error,
                        "Gagal Menghapus",
                        "Gagal menghapus pengaturan #" + target.getId(),
                        () -> {
                            entries.remove(row);
                            selectedRowIndex = -1;
                            view.setPengaturanList(entries);
                            if (entries.isEmpty()) {
                                enterCreateMode();
                            } else {
                                populateFormFromSelectedRow();
                            }
                            view.setStatus("● Pengaturan '" + target.getNamaTurnamen()
                                    + "' dihapus lokal (mode offline).", UiTheme.WARNING);
                        }));
    }

    private void handleMutationFailure(Exception error, String dialogTitle, String logPrefix, Runnable offlineFallback) {
        view.setSimpanEnabled(true);
        LOGGER.log(Level.WARNING, logPrefix, error);
        boolean offlineOk = sampleMode
                ? ErrorHandler.canUseSampleData(error)
                : ErrorHandler.isServiceUnavailable(error);
        if (offlineOk) {
            sampleMode = true;
            offlineFallback.run();
        } else {
            view.showErrorDialog(dialogTitle, ErrorHandler.describe(error));
        }
    }

    private PengaturanTurnamen validateAndBuildModel(PengaturanTurnamen existing) throws ValidationException {
        CabangGame game = view.getSelectedGame();
        if (game == null) {
            view.focusGameSelector();
            throw new ValidationException("Cabang Game wajib dipilih.");
        }
        String nama = view.getNamaTurnamenInput() == null ? "" : view.getNamaTurnamenInput().trim();
        if (nama.isEmpty()) {
            view.focusNamaTurnamen();
            throw new ValidationException("Nama turnamen wajib diisi.");
        }
        String host = view.getWsHostInput() == null ? "" : view.getWsHostInput().trim();
        if (host.isEmpty()) {
            view.focusWsHost();
            throw new ValidationException("WS Host wajib diisi.");
        }
        int wsPort = view.getWsPortInput();
        if (wsPort < 1024 || wsPort > 65535) {
            throw new ValidationException("WS Port harus berada di antara 1024 dan 65535.");
        }

        PengaturanTurnamen.FormatTurnamen format = view.getSelectedFormatTurnamen();
        PengaturanTurnamen.SistemEliminasi eliminasi = view.getSelectedSistemEliminasi();
        boolean hasLiga = format != PengaturanTurnamen.FormatTurnamen.KNOCKOUT_ONLY;
        boolean hasKnockout = format != PengaturanTurnamen.FormatTurnamen.LIGA_ONLY;
        boolean isHybrid = format == PengaturanTurnamen.FormatTurnamen.LIGA_KNOCKOUT;

        int poinMenang = hasLiga ? view.getPoinMenangInput() : 0;
        int poinSeri = hasLiga ? view.getPoinSeriInput() : 0;
        int poinKalah = hasLiga ? view.getPoinKalahInput() : 0;
        if (hasLiga) {
            if (poinMenang < 0 || poinSeri < 0 || poinKalah < 0) {
                throw new ValidationException("Poin pertandingan tidak boleh bernilai negatif.");
            }
            if (poinMenang < poinSeri || poinSeri < poinKalah) {
                throw new ValidationException("Aturan poin harus memenuhi Poin Menang >= Poin Seri >= Poin Kalah.");
            }
        }

        int boLiga = hasLiga ? view.getBoLigaInput() : 0;
        if (hasLiga && boLiga <= 0) {
            throw new ValidationException("Format BO Liga harus lebih besar dari 0.");
        }

        int boPlayoff = hasKnockout ? view.getBoPlayoffInput() : 0;
        if (hasKnockout && boPlayoff <= 0) {
            throw new ValidationException("Format BO Playoff / Knockout harus lebih besar dari 0.");
        }

        int topLolos = isHybrid ? view.getTopPlayoffInput() : 0;
        if (isHybrid && topLolos < 2) {
            throw new ValidationException("Jumlah tim lolos playoff minimal 2.");
        }

        PengaturanTurnamen model = existing != null ? new PengaturanTurnamen(existing) : new PengaturanTurnamen();
        model.setIdGame(game.getId());
        model.setNamaGame(game.getNamaGame());
        model.setSingkatanGame(game.getSingkatan());
        model.setKodeGame(game.getSingkatan());
        model.setNamaTurnamen(nama);
        model.setFormatTurnamen(format.name());
        model.setSistemEliminasi((hasKnockout ? eliminasi : PengaturanTurnamen.SistemEliminasi.SINGLE).name());
        model.setPoinMenang(poinMenang);
        model.setPoinSeri(poinSeri);
        model.setPoinKalah(poinKalah);
        model.setBoLiga(boLiga);
        model.setBoPlayoff(boPlayoff);
        model.setTopLolosPlayoff(topLolos);
        model.setWsHost(host);
        model.setWsPort(wsPort);
        return model;
    }

    private boolean applyRows(List<PengaturanTurnamen> list, boolean preserveFormIfEditing) {
        Integer prevId = (selectedRowIndex >= 0 && selectedRowIndex < entries.size())
                ? entries.get(selectedRowIndex).getId()
                : null;
        entries.clear();
        entries.addAll(list);

        if (preserveFormIfEditing && view.isFormEditingInProgress()) {
            selectedRowIndex = findIndexById(entries, prevId);
            view.setPengaturanListPreservingSelection(entries, prevId);
            return true;
        }

        view.setPengaturanList(entries);
        if (entries.isEmpty()) {
            enterCreateMode();
        } else {
            populateFormFromSelectedRow();
        }
        return false;
    }

    private static int findIndexById(List<PengaturanTurnamen> list, Integer id) {
        if (id == null) {
            return -1;
        }
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).getId() == id) {
                return i;
            }
        }
        return -1;
    }

    private void populateFormFromSelectedRow() {
        int modelRow = view.getSelectedModelRowIndex();
        if (modelRow < 0 || modelRow >= entries.size()) {
            selectedRowIndex = -1;
            view.setEditMode(false);
            return;
        }
        selectedRowIndex = modelRow;
        view.fillForm(entries.get(selectedRowIndex));
    }

    private void syncSelectedGameInForm() {
        if (selectedRowIndex >= 0 && selectedRowIndex < entries.size()) {
            view.selectGameById(entries.get(selectedRowIndex).getIdGame());
        }
    }

    private void applyLocalUpdate(int row, PengaturanTurnamen target, PengaturanTurnamen source) {
        target.setIdGame(source.getIdGame());
        target.setNamaGame(source.getNamaGame());
        target.setSingkatanGame(source.getSingkatanGame());
        target.setKodeGame(source.getKodeGame());
        target.setNamaTurnamen(source.getNamaTurnamen());
        target.setFormatTurnamen(source.getFormatTurnamen());
        target.setSistemEliminasi(source.getSistemEliminasi());
        target.setPoinMenang(source.getPoinMenang());
        target.setPoinSeri(source.getPoinSeri());
        target.setPoinKalah(source.getPoinKalah());
        target.setBoLiga(source.getBoLiga());
        target.setBoPlayoff(source.getBoPlayoff());
        target.setTopLolosPlayoff(source.getTopLolosPlayoff());
        target.setWsHost(source.getWsHost());
        target.setWsPort(source.getWsPort());
        view.updateTableRow(row, target);
    }

    private int nextLocalId() {
        return entries.stream().mapToInt(PengaturanTurnamen::getId).max().orElse(0) + 1;
    }

    private static List<PengaturanTurnamen> sampleEntries() {
        return List.of(
                new PengaturanTurnamen(1, 1, "MLBB", "Polindra Esports League S1 (MLBB)", 1, 0, 0, 3, 5, 4, "127.0.0.1", 3000),
                new PengaturanTurnamen(2, 2, "VAL", "Polindra Valorant Cup 2026", 3, 1, 0, 1, 3, 4, "127.0.0.1", 3000)
        );
    }

    public PengaturanPanel getView() {
        return view;
    }
}
