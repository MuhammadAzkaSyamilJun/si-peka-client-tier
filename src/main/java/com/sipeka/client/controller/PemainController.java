package com.sipeka.client.controller;

import com.sipeka.client.model.Pemain;
import com.sipeka.client.model.PengaturanTurnamen;
import com.sipeka.client.model.Tim;
import com.sipeka.client.service.CrudService;
import com.sipeka.client.service.SampleData;
import com.sipeka.client.util.Session;
import com.sipeka.client.util.UiTheme;
import com.sipeka.client.util.ValidationException;
import com.sipeka.client.view.component.SimpleDocumentListener;
import com.sipeka.client.view.master.PemainTab;
import com.sipeka.client.worker.ApiWorker;

import javax.swing.JOptionPane;
import javax.swing.RowFilter;
import javax.swing.Timer;
import javax.swing.table.TableModel;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * Controller MVC untuk sub-modul Data Pemain / Roster (/api/pemain):
 * menangani CRUD pemain inti & cadangan, pemuatan daftar Tim (/api/tim),
 * serta filter roster per tim & pencarian.
 */
public final class PemainController extends AbstractCrudController<Pemain, PemainTab> {
    private static final String ENDPOINT = "/pemain";
    private static final String TIM_ENDPOINT = "/tim";
    private static final String PENGATURAN_ENDPOINT = "/pengaturan";

    private final CrudService<Tim> timService;
    private final CrudService<PengaturanTurnamen> pengaturanService;
    private final Map<Integer, Integer> timToCabangMap = new HashMap<>();
    private final List<Tim> allLoadedTims = new ArrayList<>();
    private final Timer timSearchDebounce;
    private int timSearchGeneration;

    public PemainController(PemainTab view) {
        this(view,
                new CrudService<>(ENDPOINT, Pemain.class),
                new CrudService<>(TIM_ENDPOINT, Tim.class),
                new CrudService<>(PENGATURAN_ENDPOINT, PengaturanTurnamen.class));
    }

    public PemainController(PemainTab view, CrudService<Pemain> pemainService, CrudService<Tim> timService) {
        this(view, pemainService, timService, new CrudService<>(PENGATURAN_ENDPOINT, PengaturanTurnamen.class));
    }

    public PemainController(PemainTab view, CrudService<Pemain> pemainService,
                            CrudService<Tim> timService,
                            CrudService<PengaturanTurnamen> pengaturanService) {
        super(view, pemainService);
        this.timService = Objects.requireNonNull(timService, "timService");
        this.pengaturanService = Objects.requireNonNull(pengaturanService, "pengaturanService");
        this.timSearchDebounce = new Timer(280, e -> searchTimOnServer());
        this.timSearchDebounce.setRepeats(false);
        setupEventHandlers();
        loadInitialData();
    }

    @Override
    protected void setupEventHandlers() {
        super.setupEventHandlers();
        PemainTab view = getView();
        view.getTxtCariTim().getDocument().addDocumentListener((SimpleDocumentListener) e -> onTimSearchChanged());
        view.getCmbFilterTurnamen().addActionListener(e -> applyFilters());
        view.getTxtCari().getDocument().addDocumentListener((SimpleDocumentListener) e -> applyFilters());
        view.getItemExportPdf().addActionListener(e -> exportPdfAbsensi());
        view.getItemExportCsv().addActionListener(e -> exportCsv());
    }

    @Override
    protected void loadInitialData() {
        super.loadInitialData();
        refreshTim();
        refreshTurnamen();
    }

    // ===== Method bisnis =====

    /** Memuat ulang daftar tim untuk combo form secara asynchronous. */
    public void refreshTim() {
        loadLookup(timService::findAll, SampleData::tims, timList -> {
            allLoadedTims.clear();
            allLoadedTims.addAll(timList);
            timToCabangMap.clear();
            for (Tim tim : timList) {
                timToCabangMap.put(tim.getId(), tim.getIdCabang());
            }
            applyLocalTimFilter(getView().getTimSearchKeyword());
            applyFilters();
        });
    }

    private void onTimSearchChanged() {
        String keyword = getView().getTimSearchKeyword();
        applyLocalTimFilter(keyword);
        timSearchDebounce.restart();
    }

    private void applyLocalTimFilter(String keyword) {
        String lower = keyword == null ? "" : keyword.trim().toLowerCase(Locale.ROOT);
        if (lower.isEmpty()) {
            getView().setTimOptions(allLoadedTims);
            return;
        }
        List<Tim> filtered = new ArrayList<>();
        for (Tim tim : allLoadedTims) {
            if (containsIgnoreCase(tim.getNamaTim(), lower)
                    || containsIgnoreCase(tim.getTag(), lower)
                    || containsIgnoreCase(tim.getNamaKapten(), lower)) {
                filtered.add(tim);
            }
        }
        getView().setTimOptions(filtered);
    }

    private void searchTimOnServer() {
        String keyword = getView().getTimSearchKeyword();
        if (keyword.isBlank() || Session.isOfflineMode()) {
            return;
        }
        final int generation = ++timSearchGeneration;
        ApiWorker.run(
                () -> timService.search(keyword),
                results -> {
                    if (generation != timSearchGeneration) {
                        return;
                    }
                    if (!keyword.equals(getView().getTimSearchKeyword())) {
                        return;
                    }
                    for (Tim tim : results) {
                        timToCabangMap.put(tim.getId(), tim.getIdCabang());
                    }
                    getView().setTimOptions(results);
                },
                error -> {
                    // Tetap gunakan hasil filter lokal jika server search gagal
                });
    }

    /** Memuat ulang daftar turnamen/kompetisi secara read-only untuk filter tabel. */
    public void refreshTurnamen() {
        loadLookup(pengaturanService::findAll, PemainController::sampleTurnamen, getView()::setTurnamenOptions);
    }

    private static List<PengaturanTurnamen> sampleTurnamen() {
        return List.of(
                new PengaturanTurnamen(1, 1, "MLBB", "Polindra Esports League S1 (MLBB)", 1, 0, 0, 3, 5, 4, "127.0.0.1", 3000),
                new PengaturanTurnamen(2, 2, "VAL", "Polindra Valorant Cup 2026", 3, 1, 0, 1, 3, 4, "127.0.0.1", 3000)
        );
    }

    @Override
    protected Pemain validateAndBuildModel() throws ValidationException {
        PemainTab view = getView();
        Tim tim = requireSelection(view.getSelectedTim(), view.getCmbTim(), "Tim");
        if (tim.getId() <= 0) {
            view.getTxtCariTim().requestFocusInWindow();
            throw new ValidationException("Tim tidak ditemukan. Pilih tim yang valid.");
        }
        String nickname = requireText(view.getNicknameInput(), view.getTxtNickname(), "Nickname");
        String namaLengkap = requireText(view.getNamaLengkapInput(), view.getTxtNamaLengkap(), "Nama Lengkap");
        String roleIngame = requireText(view.getRoleIngameInput(), view.getCmbRoleIngame(), "Role In-Game");
        String status = requireSelection(view.getSelectedStatus(), view.getCmbStatus(), "Status Roster");
        return new Pemain(0, tim.getId(), tim.getNamaTim(), nickname, namaLengkap, roleIngame, status);
    }

    @Override
    protected List<Pemain> createSampleData() {
        return SampleData.pemains();
    }

    @Override
    protected void onDataLoaded() {
        PengaturanTurnamen filter = getView().getSelectedFilterTurnamen();
        if ((filter != null && filter.getId() != 0) || !getView().getSearchKeyword().isEmpty()) {
            applyFilters();
        }
    }

    private void applyFilters() {
        PemainTab view = getView();
        PengaturanTurnamen filter = view.getSelectedFilterTurnamen();
        int targetGameId = (filter != null && filter.getId() != 0) ? filter.getIdGame() : 0;
        String keyword = view.getSearchKeyword().toLowerCase(Locale.ROOT);
        List<Pemain> items = getDisplayedItems();

        view.applyRowFilter(new RowFilter<>() {
            @Override
            public boolean include(Entry<? extends TableModel, ? extends Integer> entry) {
                int index = entry.getIdentifier();
                if (index < 0 || index >= items.size()) {
                    return false;
                }
                Pemain pemain = items.get(index);
                boolean turnamenMatch = targetGameId == 0
                        || Integer.valueOf(targetGameId).equals(timToCabangMap.get(pemain.getIdTim()));
                boolean keywordMatch = keyword.isEmpty()
                        || containsIgnoreCase(pemain.getNickname(), keyword)
                        || containsIgnoreCase(pemain.getNamaLengkap(), keyword)
                        || containsIgnoreCase(pemain.getRoleIngame(), keyword);
                return turnamenMatch && keywordMatch;
            }
        });
        long inti = items.stream()
                .filter(p -> targetGameId == 0
                        || Integer.valueOf(targetGameId).equals(timToCabangMap.get(p.getIdTim())))
                .filter(p -> Pemain.STATUS_INTI.equalsIgnoreCase(p.getStatusPemain()))
                .count();
        view.showStatus("Menampilkan " + view.getVisibleRowCount() + " pemain • " + inti + " pemain inti"
                + (targetGameId == 0 ? " (semua turnamen)." : " pada turnamen terpilih."), UiTheme.TEXT_MUTED);
    }

    private void exportCsv() {
        runCsvExport(
                "Simpan Laporan Roster Pemain (CSV)",
                "laporan-pemain.csv",
                "Tidak ada data pemain untuk diekspor.",
                "Mengekspor data pemain ke CSV...",
                "ID,Tim,Nickname,Nama Lengkap,Role In-Game,Status Roster",
                pemain -> String.join(",",
                        csvCell(String.valueOf(pemain.getId())),
                        csvCell(pemain.getNamaTim()),
                        csvCell(pemain.getNickname()),
                        csvCell(pemain.getNamaLengkap()),
                        csvCell(pemain.getRoleIngame()),
                        csvCell(pemain.getStatusPemain())),
                "pemain");
    }

    private void exportPdfAbsensi() {
        PemainTab view = getView();
        List<Pemain> visibleItems = getVisibleItems();
        if (visibleItems.isEmpty()) {
            view.showWarningDialog("Export PDF Absensi", "Tidak ada data pemain yang tampil untuk diekspor.");
            return;
        }

        PengaturanTurnamen turnamenFilter = view.getSelectedFilterTurnamen();
        boolean allTurnamen = turnamenFilter == null || turnamenFilter.getId() == 0;
        if (allTurnamen) {
            int confirm = JOptionPane.showConfirmDialog(view,
                    "Filter saat ini menampilkan semua game/turnamen. Tetap lanjutkan export seluruh data?",
                    "Konfirmasi Export PDF", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
            if (confirm != JOptionPane.YES_OPTION) {
                return;
            }
        }

        String turnamenLabel = !allTurnamen ? turnamenFilter.toString() : "Semua Turnamen";
        String cabangLabel = (!allTurnamen
                && turnamenFilter.getSingkatanGame() != null && !turnamenFilter.getSingkatanGame().isBlank())
                ? turnamenFilter.getSingkatanGame()
                : "Semua Cabang";
        String filterInfo = "Cabang: " + cabangLabel + "  |  Turnamen: " + turnamenLabel;

        visibleItems.sort(Comparator
                .comparing((Pemain p) -> nullToEmpty(p.getNamaTim()), String.CASE_INSENSITIVE_ORDER)
                .thenComparingInt(p -> Pemain.STATUS_INTI.equalsIgnoreCase(p.getStatusPemain()) ? 0 : 1)
                .thenComparing(p -> nullToEmpty(p.getNickname()), String.CASE_INSENSITIVE_ORDER));

        String[] headers = {"No", "Nama Tim", "Nickname", "Nama Lengkap", "Role", "Status Roster", "Tanda Tangan / Paraf"};
        float[] widths = {7f, 16f, 13f, 18f, 12f, 11f, 23f};

        runPdfAttendanceExport(
                "Simpan Daftar Hadir Pemain / Roster (PDF)",
                "absensi-pemain.pdf",
                visibleItems,
                "Daftar Hadir Per Anggota / Roster",
                filterInfo,
                headers,
                widths,
                (no, pemain) -> new String[]{
                        String.valueOf(no),
                        nullToEmpty(pemain.getNamaTim()),
                        nullToEmpty(pemain.getNickname()),
                        nullToEmpty(pemain.getNamaLengkap()),
                        nullToEmpty(pemain.getRoleIngame()),
                        nullToEmpty(pemain.getStatusPemain()),
                        ""
                },
                "Membuat PDF absensi pemain...",
                "pemain");
    }
}
