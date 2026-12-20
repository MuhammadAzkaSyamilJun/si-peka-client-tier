package com.sipeka.client.controller;

import com.sipeka.client.model.CabangGame;
import com.sipeka.client.model.PengaturanTurnamen;
import com.sipeka.client.service.CrudService;
import com.sipeka.client.service.SampleData;
import com.sipeka.client.util.ErrorHandler;
import com.sipeka.client.util.UiTheme;
import com.sipeka.client.util.ValidationException;
import com.sipeka.client.view.PengaturanPanel;
import com.sipeka.client.worker.ApiWorker;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Controller MVC untuk Modul 4 — Pengaturan Turnamen &amp; WebSocket (/api/pengaturan):
 * mengelola pemuatan data pengaturan &amp; cabang game (/api/cabang-game), seleksi tabel,
 * mode tambah baru / ubah / hapus, validasi input, dan eksekusi via {@link ApiWorker}.
 */
public final class PengaturanController {
    private static final Logger LOGGER = Logger.getLogger(PengaturanController.class.getName());
    private static final String ENDPOINT = "/pengaturan";
    private static final String CABANG_ENDPOINT = "/cabang-game";

    private final PengaturanPanel view;
    private final CrudService<PengaturanTurnamen> service;
    private final CrudService<CabangGame> cabangService;
    private final List<PengaturanTurnamen> entries = new ArrayList<>();
    private int selectedRowIndex = -1;
    private boolean sampleMode;

    public PengaturanController(PengaturanPanel view) {
        this(view,
                new CrudService<>(ENDPOINT, PengaturanTurnamen.class),
                new CrudService<>(CABANG_ENDPOINT, CabangGame.class));
    }

    public PengaturanController(PengaturanPanel view,
                                CrudService<PengaturanTurnamen> service,
                                CrudService<CabangGame> cabangService) {
        this.view = Objects.requireNonNull(view, "view");
        this.service = Objects.requireNonNull(service, "service");
        this.cabangService = Objects.requireNonNull(cabangService, "cabangService");
        setupEventHandlers();
        loadInitialData();
    }

    private void setupEventHandlers() {
        view.getBtnRefresh().addActionListener(e -> reloadAll());
        view.getBtnSimpan().addActionListener(e -> handleSave());
        view.getBtnReset().addActionListener(e -> enterCreateMode());
        view.getBtnHapus().addActionListener(e -> handleDelete());
        view.getTable().getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                populateFormFromSelectedRow();
            }
        });
    }

    private void loadInitialData() {
        reloadAll();
    }

    /** Memuat ulang daftar cabang game dan pengaturan turnamen dari server. */
    public void reloadAll() {
        refreshCabangGames();
        reload(null);
    }

    /** Memuat ulang daftar pengaturan turnamen dari PHP REST API secara asynchronous. */
    public void reload() {
        reload(null);
    }

    public void reload(String successMessage) {
        view.setRefreshEnabled(false);
        view.setStatus("Memuat pengaturan turnamen secara asynchronous (SwingWorker)...", UiTheme.TEXT_MUTED);

        ApiWorker.run(service::findAll,
                rows -> {
                    sampleMode = false;
                    applyRows(rows);
                    String statusText = successMessage != null
                            ? "● " + successMessage
                            : "● Terhubung ke server (" + service.getEndpoint() + ")";
                    view.setStatus(statusText, UiTheme.SUCCESS);
                    view.setRefreshEnabled(true);
                },
                error -> {
                    view.setRefreshEnabled(true);
                    LOGGER.log(Level.WARNING, "Gagal memuat pengaturan dari API", error);
                    if (ErrorHandler.canUseSampleData(error)) {
                        sampleMode = true;
                        applyRows(sampleEntries());
                        view.setStatus("● Server API belum aktif — menampilkan data sampel (mode offline)", UiTheme.WARNING);
                    } else {
                        view.setStatus(ErrorHandler.describe(error), UiTheme.DANGER);
                    }
                });
    }

    /** Memuat daftar cabang game dari GET /api/cabang-game ke JComboBox via SwingWorker. */
    public void refreshCabangGames() {
        ApiWorker.run(cabangService::findAll,
                games -> {
                    view.setGameOptions(games);
                    syncSelectedGameInForm();
                },
                error -> {
                    LOGGER.log(Level.WARNING, "Gagal memuat cabang game dari API", error);
                    if (ErrorHandler.canUseSampleData(error)) {
                        view.setGameOptions(SampleData.cabangGames());
                        syncSelectedGameInForm();
                    } else {
                        view.setStatus(ErrorHandler.describe(error), UiTheme.DANGER);
                    }
                });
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
                        String msg = "Pengaturan '" + payload.getNamaTurnamen() + "' berhasil diperbarui.";
                        reload(msg);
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
                        String msg = "Turnamen '" + payload.getNamaTurnamen() + "' berhasil ditambahkan.";
                        reload(msg);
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
                    String msg = "Pengaturan '" + target.getNamaTurnamen() + "' berhasil dihapus.";
                    selectedRowIndex = -1;
                    reload(msg);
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
            view.getCmbGame().requestFocusInWindow();
            throw new ValidationException("Cabang Game wajib dipilih.");
        }
        String nama = view.getNamaTurnamenInput() == null ? "" : view.getNamaTurnamenInput().trim();
        if (nama.isEmpty()) {
            view.getTxtNamaTurnamen().requestFocusInWindow();
            throw new ValidationException("Nama turnamen wajib diisi.");
        }
        String host = view.getWsHostInput() == null ? "" : view.getWsHostInput().trim();
        if (host.isEmpty()) {
            view.getTxtWsHost().requestFocusInWindow();
            throw new ValidationException("WS Host wajib diisi.");
        }
        int wsPort = view.getWsPortInput();
        if (wsPort < 1024 || wsPort > 65535) {
            throw new ValidationException("WS Port harus berada di antara 1024 dan 65535.");
        }

        int poinMenang = view.getPoinMenangInput();
        int poinSeri = view.getPoinSeriInput();
        int poinKalah = view.getPoinKalahInput();
        if (poinMenang < 0 || poinSeri < 0 || poinKalah < 0) {
            throw new ValidationException("Poin pertandingan tidak boleh bernilai negatif.");
        }
        if (poinMenang < poinSeri || poinSeri < poinKalah) {
            throw new ValidationException("Aturan poin harus memenuhi Poin Menang >= Poin Seri >= Poin Kalah.");
        }
        int boLiga = view.getBoLigaInput();
        int boPlayoff = view.getBoPlayoffInput();
        if (boLiga <= 0 || boPlayoff <= 0) {
            throw new ValidationException("Format Best-Of (BO) harus lebih besar dari 0.");
        }
        int topLolos = view.getTopPlayoffInput();
        if (topLolos < 2) {
            throw new ValidationException("Jumlah tim lolos playoff minimal 2.");
        }

        PengaturanTurnamen model = existing != null ? new PengaturanTurnamen(existing) : new PengaturanTurnamen();
        model.setIdGame(game.getId());
        model.setNamaGame(game.getNamaGame());
        model.setSingkatanGame(game.getSingkatan());
        model.setNamaTurnamen(nama);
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

    private void applyRows(List<PengaturanTurnamen> list) {
        entries.clear();
        entries.addAll(list);
        view.setPengaturanList(entries);
        if (entries.isEmpty()) {
            enterCreateMode();
        } else {
            populateFormFromSelectedRow();
        }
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
        target.setNamaTurnamen(source.getNamaTurnamen());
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
