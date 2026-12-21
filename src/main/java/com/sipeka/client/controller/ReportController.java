package com.sipeka.client.controller;

import com.sipeka.client.api.ApiClient;
import com.sipeka.client.model.ArusKasReport;
import com.sipeka.client.model.KasTransaksi;
import com.sipeka.client.model.KompetisiReport;
import com.sipeka.client.util.ErrorHandler;
import com.sipeka.client.util.PdfExporter;
import com.sipeka.client.util.Session;
import com.sipeka.client.view.ReportPanel;
import com.sipeka.client.worker.ApiWorker;

import javax.swing.*;
import javax.swing.RowFilter;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.TableModel;
import java.awt.*;
import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Controller MVC untuk Modul 6 — Report / Laporan ({@link ReportPanel}).
 * <p>
 * Mengelola seluruh komunikasi REST API (/api/report/arus-kas dan /api/report/kompetisi)
 * melalui {@link ApiWorker} (SwingWorker), validasi filter periode, event listener tombol,
 * penanganan error non-blocking untuk endpoint 404, serta fallback data sampel saat offline.
 */
public final class ReportController {
    private static final String EP_ARUS_KAS = "/report/arus-kas";
    private static final String EP_KOMPETISI = "/report/kompetisi";

    private static final int POIN_MENANG = 1;
    private static final int SLOT_PLAYOFFS = ReportPanel.SLOT_PLAYOFFS;

    /** {nama tim, singkatan, menang, kalah, game menang, game kalah} — data sampel offline. */
    private static final Object[][] KLASEMEN_MLBB = {
            {"Polindra Phoenix", "PLX", 3, 0, 6, 1},
            {"Indramayu Garuda", "IDG", 1, 1, 2, 2},
            {"Cyber Pantura",    "CYP", 1, 1, 3, 3},
            {"Bima Sakti Squad", "BSS", 1, 1, 2, 3},
            {"Cantigi Knight",   "CTK", 0, 1, 1, 2},
            {"Cimanuk Esports",  "CMK", 0, 2, 1, 4}
    };

    private static final Object[][] KLASEMEN_VALORANT = {
            {"Polindra Valorant", "PLV", 2, 0, 4, 1},
            {"Phantom Five",      "PH5", 1, 1, 2, 2},
            {"Vanguard ID",       "VGD", 0, 2, 1, 4}
    };

    private final ReportPanel view;
    private final ApiClient api;

    private KompetisiReport apiKompetisiCache;
    private boolean hasApiKompetisi;
    private boolean hasArusKasRows;

    public ReportController(ReportPanel view) {
        this(view, ApiClient.getInstance());
    }

    public ReportController(ReportPanel view, ApiClient api) {
        this.view = Objects.requireNonNull(view, "view");
        this.api = Objects.requireNonNull(api, "api");
        setupEventHandlers();
        loadInitialData();
    }

    // ===== Siklus Hidup Controller =====

    private void setupEventHandlers() {
        if (view.hasArusKasTab()) {
            view.getBtnTerapkanFilter().addActionListener(e -> handleTerapkanFilter());
            view.getBtnResetFilter().addActionListener(e -> handleResetFilter());
            view.getBtnExportArusPdf().addActionListener(e ->
                    handleExportPdf(view, view.getArusKasTable(), "Laporan Arus Kas"));
            view.getArusKasTable().getRowSorter().addRowSorterListener(e -> refreshArusSummaryFromTable());
        }

        view.getCbTurnamen().addActionListener(e -> renderKompetisi(view.getSelectedTurnamen()));
        view.getBtnExportKompetisiPdf().addActionListener(e ->
                handleExportPdf(view, view.getKlasemenTable(),
                        "Laporan Kompetisi - " + view.getSelectedTurnamen()));
    }

    private void loadInitialData() {
        if (Session.isOfflineMode()) {
            if (view.hasArusKasTab()) {
                populateArusKasSample();
            }
            renderKompetisi(ReportPanel.T_MLBB);
        } else {
            reload();
        }
    }

    public void reload() {
        if (Session.hasAksesKas() && view.hasArusKasTab()) {
            loadArusKasFromApi();
        }
        loadKompetisiFromApi();
    }

    // ===== Tab 1: Laporan Arus Kas =====

    private void loadArusKasFromApi() {
        ApiWorker.run(() -> api.get(EP_ARUS_KAS, ArusKasReport.class),
                this::applyArusKasReport,
                error -> {
                    System.err.println("[ReportController] Gagal memuat laporan arus kas dari API: " + error.getMessage());
                    if (ErrorHandler.isEndpointMissing(error)) {
                        // Non-blocking: jangan tampilkan popup JOptionPane jika endpoint 404
                        System.err.println("[ReportController] Endpoint GET /api/report/arus-kas belum tersedia (HTTP 404).");
                        view.clearArusSummary();
                    } else if (ErrorHandler.canUseSampleData(error)) {
                        if (!hasArusKasRows) {
                            populateArusKasSample();
                        }
                    } else {
                        view.showError("Gagal Memuat Laporan Arus Kas", ErrorHandler.describe(error));
                    }
                });
    }

    private void applyArusKasReport(ArusKasReport report) {
        if (report == null) {
            view.clearArusSummary();
            return;
        }
        List<KasTransaksi> chronological = new ArrayList<>(report.getTransaksi());
        Collections.reverse(chronological);

        List<Object[]> rows = new ArrayList<>();
        Set<String> kategoriSet = new LinkedHashSet<>();
        long saldo = 0;
        for (KasTransaksi t : chronological) {
            long masuk = Math.round(t.getKasMasuk());
            long admin = Math.round(t.getBiayaAdmin());
            long keluar = Math.round(t.getKasKeluar());
            long bersih = Math.round(t.getNominalBersih());
            saldo += bersih;
            kategoriSet.add(t.getNamaKategori());
            rows.add(new Object[]{
                    t.getTanggalWaktu(),
                    t.getNoTransaksi(),
                    t.getNamaKategori(),
                    t.getJenis(),
                    t.getMetodePembayaran(),
                    masuk, admin, keluar, bersih, saldo
            });
        }
        hasArusKasRows = !rows.isEmpty();
        view.setArusKasRows(rows);
        view.updateKategoriFilter(kategoriSet);
        refreshArusSummaryFromTable();
    }

    private void populateArusKasSample() {
        List<Object[]> rows = new ArrayList<>();
        Set<String> kategoriSet = new LinkedHashSet<>();
        long saldo = 0;
        for (KasTransaksi t : KasController.sampleTransaksi()) {
            long masuk = Math.round(t.getKasMasuk());
            long admin = Math.round(t.getBiayaAdmin());
            long keluar = Math.round(t.getKasKeluar());
            long bersih = Math.round(t.getNominalBersih());
            saldo += bersih;
            kategoriSet.add(t.getNamaKategori());
            rows.add(new Object[]{
                    t.getTanggalWaktu(),
                    t.getNoTransaksi(),
                    t.getNamaKategori(),
                    t.getJenis(),
                    t.getMetodePembayaran(),
                    masuk, admin, keluar, bersih, saldo
            });
        }
        hasArusKasRows = !rows.isEmpty();
        view.setArusKasRows(rows);
        view.updateKategoriFilter(kategoriSet);
        refreshArusSummaryFromTable();
    }

    private void handleTerapkanFilter() {
        String awal = safeTrim(view.getArusAwalInput());
        String akhir = safeTrim(view.getArusAkhirInput());
        if (!awal.matches("\\d{4}-\\d{2}-\\d{2}") || !akhir.matches("\\d{4}-\\d{2}-\\d{2}")) {
            view.showWarning("Format periode harus yyyy-MM-dd.");
            return;
        }
        String jenis = view.getArusJenisInput();
        String kategori = view.getArusKategoriSelectedIndex() <= 0 ? null : view.getArusKategoriInput();

        view.applyArusKasFilter(new RowFilter<>() {
            @Override
            public boolean include(Entry<? extends TableModel, ? extends Integer> e) {
                String val = String.valueOf(e.getValue(0));
                String tgl = val.length() >= 10 ? val.substring(0, 10) : val;
                return tgl.compareTo(awal) >= 0 && tgl.compareTo(akhir) <= 0
                        && ("Semua".equals(jenis) || jenis.equals(e.getValue(3)))
                        && (kategori == null || kategori.equals(e.getValue(2)));
            }
        });
    }

    private void handleResetFilter() {
        view.resetArusFilterInputs();
        handleTerapkanFilter();
    }

    private void refreshArusSummaryFromTable() {
        JTable table = view.getArusKasTable();
        if (table == null) {
            return;
        }
        long masuk = 0, admin = 0, keluar = 0, bersih = 0;
        TableModel m = table.getModel();
        for (int i = 0; i < table.getRowCount(); i++) {
            int r = table.convertRowIndexToModel(i);
            masuk += (Long) m.getValueAt(r, 5);
            admin += (Long) m.getValueAt(r, 6);
            keluar += (Long) m.getValueAt(r, 7);
            bersih += (Long) m.getValueAt(r, 8);
        }
        view.updateArusSummary(masuk, admin, keluar, bersih);
    }

    // ===== Tab 2: Laporan Kompetisi =====

    private void loadKompetisiFromApi() {
        ApiWorker.run(() -> api.get(EP_KOMPETISI, KompetisiReport.class),
                this::applyKompetisiReport,
                error -> {
                    System.err.println("[ReportController] Gagal memuat laporan kompetisi dari API: " + error.getMessage());
                    if (ErrorHandler.isEndpointMissing(error)) {
                        // Non-blocking: jangan tampilkan popup JOptionPane jika endpoint 404
                        System.err.println("[ReportController] Endpoint GET /api/report/kompetisi belum tersedia (HTTP 404).");
                        hasApiKompetisi = false;
                        apiKompetisiCache = null;
                        view.clearKompetisiStats();
                    } else if (ErrorHandler.canUseSampleData(error)) {
                        hasApiKompetisi = false;
                        apiKompetisiCache = null;
                        renderKompetisi(view.getSelectedTurnamen());
                    } else {
                        view.showError("Gagal Memuat Laporan Kompetisi", ErrorHandler.describe(error));
                    }
                });
    }

    private void applyKompetisiReport(KompetisiReport report) {
        apiKompetisiCache = report;
        hasApiKompetisi = report != null;
        if (report == null) {
            view.clearKompetisiStats();
            return;
        }

        Set<String> names = new LinkedHashSet<>();
        for (KompetisiReport.KlasemenEntry k : report.getKlasemen()) {
            if (!k.getNamaTurnamen().isBlank()) names.add(k.getNamaTurnamen());
        }
        for (KompetisiReport.TurnamenStat t : report.getTurnamen()) {
            if (!t.getNamaTurnamen().isBlank()) names.add(t.getNamaTurnamen());
        }
        for (KompetisiReport.PertandinganEntry p : report.getPertandingan()) {
            if (!p.getNamaTurnamen().isBlank()) names.add(p.getNamaTurnamen());
        }
        view.setTurnamenOptions(names);
        renderKompetisi(view.getSelectedTurnamen());
    }

    private void renderKompetisi(String turnamen) {
        if (turnamen == null) {
            return;
        }
        if (hasApiKompetisi && apiKompetisiCache != null) {
            if (!apiKompetisiCache.getKlasemen().isEmpty()) {
                renderApiKlasemen(turnamen);
            } else {
                renderApiTurnamenSummary(turnamen);
            }
            return;
        }
        renderSampleKlasemen(turnamen);
    }

    private void renderApiKlasemen(String turnamen) {
        List<Object[]> rows = new ArrayList<>();
        int topSlot = SLOT_PLAYOFFS;
        for (KompetisiReport.KlasemenEntry k : apiKompetisiCache.getKlasemen()) {
            if (!turnamen.equals(k.getNamaTurnamen())) {
                continue;
            }
            if (k.getTopLolosPlayoff() > 0) {
                topSlot = k.getTopLolosPlayoff();
            }
            rows.add(new Object[]{
                    0,
                    k.getNamaTim(),
                    k.getSingkatanTim(),
                    k.getMain(),
                    k.getMenang(),
                    k.getKalah(),
                    k.getGameWin(),
                    k.getGameLose(),
                    k.getNetGameWin(),
                    k.getPoin(),
                    ""
            });
        }
        int matchCount = 0;
        int gameCount = 0;
        for (KompetisiReport.PertandinganEntry m : apiKompetisiCache.getPertandingan()) {
            if (turnamen.equals(m.getNamaTurnamen())) {
                matchCount++;
                gameCount += m.getSkorA() + m.getSkorB();
            }
        }
        for (int i = 0; i < rows.size(); i++) {
            Object[] r = rows.get(i);
            r[0] = i + 1;
            r[10] = i < topSlot ? "LOLOS PLAYOFFS" : "ELIMINASI";
        }
        view.setKlasemenRows(rows);
        String pemuncak = rows.isEmpty() ? "-" : rows.get(0)[1] + " (" + rows.get(0)[9] + " poin)";
        view.updateKompetisiStats(rows.size() + " Tim", matchCount + " Match", gameCount + " Game", pemuncak);
    }

    /**
     * Fallback saat /api/report/kompetisi mengembalikan ringkasan + turnamen + per_cabang_game
     * (sesuai ReportService.php di si-peka-application-tier).
     */
    private void renderApiTurnamenSummary(String turnamen) {
        KompetisiReport.Ringkasan ring = apiKompetisiCache.getRingkasan();
        KompetisiReport.TurnamenStat selected = null;
        for (KompetisiReport.TurnamenStat t : apiKompetisiCache.getTurnamen()) {
            if (turnamen.equals(t.getNamaTurnamen())) {
                selected = t;
                break;
            }
        }

        int jmlTim = ring != null ? ring.getTotalTim() : 0;
        int jmlMatch = selected != null ? selected.getTotalPertandingan()
                : (ring != null ? ring.getTotalPertandingan() : 0);
        int jmlFase = selected != null ? selected.getTotalFase()
                : (ring != null ? ring.getTotalFase() : 0);

        if (selected != null) {
            for (KompetisiReport.CabangGameStat cg : apiKompetisiCache.getPerCabangGame()) {
                if (cg.getId() == selected.getIdGame()) {
                    jmlTim = cg.getTotalTim();
                    break;
                }
            }
        }

        String infoTurnamen = selected != null
                ? selected.getSingkatanGame() + " (" + selected.getPertandinganSelesai() + "/" + selected.getTotalPertandingan() + " selesai)"
                : "-";

        view.setKlasemenRows(Collections.emptyList());
        view.updateKompetisiStats(jmlTim + " Tim", jmlMatch + " Match", jmlFase + " Fase", infoTurnamen);
    }

    private void renderSampleKlasemen(String turnamen) {
        Object[][] src = ReportPanel.T_VALORANT.equals(turnamen) ? KLASEMEN_VALORANT : KLASEMEN_MLBB;
        List<Object[]> rows = new ArrayList<>();
        int totalMatch = 0;
        int totalGame = 0;
        for (Object[] s : src) {
            int w = (Integer) s[2];
            int l = (Integer) s[3];
            int gw = (Integer) s[4];
            int gl = (Integer) s[5];
            rows.add(new Object[]{0, s[0], s[1], w + l, w, l, gw, gl, gw - gl, w * POIN_MENANG, ""});
            totalMatch += w;
            totalGame += gw;
        }
        rows.sort((a, b) -> {
            int c = Integer.compare((Integer) b[9], (Integer) a[9]);
            if (c == 0) c = Integer.compare((Integer) b[8], (Integer) a[8]);
            if (c == 0) c = Integer.compare((Integer) b[6], (Integer) a[6]);
            return c;
        });

        for (int i = 0; i < rows.size(); i++) {
            Object[] r = rows.get(i);
            r[0] = i + 1;
            r[10] = i < SLOT_PLAYOFFS ? "LOLOS PLAYOFFS" : "ELIMINASI";
        }
        view.setKlasemenRows(rows);
        String pemuncak = rows.isEmpty() ? "-" : rows.get(0)[1] + " (" + rows.get(0)[9] + " poin)";
        view.updateKompetisiStats(rows.size() + " Tim", totalMatch + " Match", totalGame + " Game", pemuncak);
    }

    // ===== Dialog "Simpan Laporan PDF" — JFileChooser standar (tidak rusak) =====

    private void handleExportPdf(Component parent, JTable table, String title) {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Simpan Laporan PDF");
        chooser.setSelectedFile(new File(sanitizeFileName(title) + ".pdf"));
        chooser.setFileFilter(new FileNameExtensionFilter("PDF Document (*.pdf)", "pdf"));

        int result = chooser.showSaveDialog(parent);
        if (result != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File file = chooser.getSelectedFile();
        try {
            PdfExporter.export(table, title, file);
            JOptionPane.showMessageDialog(parent,
                    "Laporan berhasil diekspor ke:\n" + file.getAbsolutePath(),
                    "Ekspor PDF", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception e) {
            JOptionPane.showMessageDialog(parent,
                    "Gagal mengekspor PDF: " + e.getMessage(),
                    "Ekspor PDF", JOptionPane.ERROR_MESSAGE);
        }
    }

    private static String sanitizeFileName(String name) {
        StringBuilder sb = new StringBuilder();
        for (char ch : name.toCharArray()) {
            if (Character.isLetterOrDigit(ch) || ch == ' ' || ch == '-' || ch == '_') {
                sb.append(ch);
            } else {
                sb.append('_');
            }
        }
        return sb.toString().trim();
    }

    private static String safeTrim(String s) {
        return s == null ? "" : s.trim();
    }
}
