package com.sipeka.client.view;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.sipeka.client.api.ApiClient;
import com.sipeka.client.api.JsonHelper;
import com.sipeka.client.util.ErrorHandler;
import com.sipeka.client.util.Session;
import com.sipeka.client.worker.ApiWorker;
import net.miginfocom.swing.MigLayout;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import static com.sipeka.client.view.UiKit.*;

/**
 * Modul 6 — Report / Laporan (PIC: Azka).
 * <ol>
 *   <li>Laporan Arus Kas — rekap kas per periode (khusus akses_kas = TRUE)</li>
 *   <li>Laporan Kompetisi — klasemen akhir &amp; status kelolosan playoffs</li>
 * </ol>
 */
public class ReportPanel extends JPanel {

    private static final String T_MLBB = "Polindra Esports League S1 (MLBB)";
    private static final String T_VALORANT = "Polindra Valorant Cup 2026";
    private static final int POIN_MENANG = 1;
    private static final int SLOT_PLAYOFFS = 4;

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

    private final JLabel lblMasuk = statValue(), lblAdmin = statValue(), lblKeluar = statValue(), lblBersih = statValue();
    private final JLabel lblJmlTim = statValue(), lblJmlMatch = statValue(), lblJmlGame = statValue(), lblPemuncak = statValue();

    private DefaultTableModel arusKasModel;
    private JTable arusKasTable;
    private JComboBox<String> cbKategoriArus;

    private final DefaultTableModel klasemenModel = model(
        new String[]{"Peringkat", "Nama Tim", "Singkatan", "Main", "Menang", "Kalah",
            "Game Menang", "Game Kalah", "Selisih Game", "Poin", "Status Fase"},
        new Class<?>[]{Integer.class, String.class, String.class, Integer.class, Integer.class, Integer.class,
            Integer.class, Integer.class, Integer.class, Integer.class, String.class});
    private final JComboBox<String> cbTurnamen = new JComboBox<>(new String[]{T_MLBB, T_VALORANT});

    private final List<JsonObject> apiKlasemenCache = new ArrayList<>();
    private final List<JsonObject> apiMatchCache = new ArrayList<>();
    private boolean hasApiKompetisi;

    public ReportPanel() {
        setLayout(new MigLayout("fill, insets 20", "[grow]", "[grow]"));
        setBackground(CONTENT_BG);

        JTabbedPane tabs = UiKit.tabs();
        if (Session.hasAksesKas()) {
            tabs.addTab("Laporan Arus Kas", createArusKasTab());
        }
        tabs.addTab("Laporan Kompetisi", createKompetisiTab());
        add(tabs, "grow");

        if (!Session.isOfflineMode()) {
            reload();
        }
    }

    public void reload() {
        if (Session.hasAksesKas() && arusKasModel != null) {
            loadArusKasFromApi();
        }
        loadKompetisiFromApi();
    }

    // =====================================================================
    // TAB 1 — LAPORAN ARUS KAS
    // =====================================================================
    private JPanel createArusKasTab() {
        JPanel wrap = tabWrapper("[][][grow]");

        arusKasModel = model(
            new String[]{"Tanggal & Waktu", "No. Transaksi", "Kategori", "Jenis", "Metode",
                "Kas Masuk", "Biaya Admin", "Kas Keluar", "Nominal Bersih", "Saldo Berjalan"},
            new Class<?>[]{String.class, String.class, String.class, String.class, String.class,
                Long.class, Long.class, Long.class, Long.class, Long.class});

        Set<String> kategoriSet = new LinkedHashSet<>();
        if (Session.isOfflineMode()) {
            populateArusKasSample(kategoriSet);
        }

        arusKasTable = table(arusKasModel);
        render(arusKasTable, centerRenderer(), 0);
        render(arusKasTable, badgeRenderer(), 3);
        render(arusKasTable, rupiahRenderer(false), 5, 6, 7);
        render(arusKasTable, rupiahRenderer(true), 8, 9);
        widths(arusKasTable, 125, 150, 145, 85, 125, 105, 95, 100, 115, 120);

        JTextField txtAwal = field("2026-11-01", "yyyy-MM-dd");
        JTextField txtAkhir = field("2026-12-31", "yyyy-MM-dd");
        JComboBox<String> cbJenis = new JComboBox<>(new String[]{"Semua", "MASUK", "KELUAR"});
        List<String> kategoriItems = new ArrayList<>();
        kategoriItems.add("Semua Kategori");
        kategoriItems.addAll(kategoriSet);
        cbKategoriArus = new JComboBox<>(kategoriItems.toArray(new String[0]));
        JButton btnTerapkan = button("Terapkan Filter", BLUE);
        JButton btnReset = button("Reset", null);

        JPanel filter = card("fillx, insets 14 18 14 18, gapx 8",
            "[][80:105]14[][80:105]14[][80:95]14[][120:180]16[][]push", "[]");
        filter.add(new JLabel("Periode:"));
        filter.add(txtAwal, "growx");
        filter.add(new JLabel("s.d."));
        filter.add(txtAkhir, "growx");
        filter.add(new JLabel("Jenis:"));
        filter.add(cbJenis, "growx");
        filter.add(new JLabel("Kategori:"));
        filter.add(cbKategoriArus, "growx");
        filter.add(btnTerapkan);
        filter.add(btnReset);

        Runnable terapkan = () -> {
            String awal = txtAwal.getText().trim(), akhir = txtAkhir.getText().trim();
            if (!awal.matches("\\d{4}-\\d{2}-\\d{2}") || !akhir.matches("\\d{4}-\\d{2}-\\d{2}")) {
                JOptionPane.showMessageDialog(this, "Format periode harus yyyy-MM-dd.", "Peringatan", JOptionPane.WARNING_MESSAGE);
                return;
            }
            String jenis = (String) cbJenis.getSelectedItem();
            String kategori = cbKategoriArus.getSelectedIndex() <= 0 ? null : (String) cbKategoriArus.getSelectedItem();
            arusKasTable.putClientProperty(EXTRA_FILTER, new RowFilter<TableModel, Integer>() {
                @Override
                public boolean include(Entry<? extends TableModel, ? extends Integer> e) {
                    String tgl = ((String) e.getValue(0)).substring(0, 10);
                    return tgl.compareTo(awal) >= 0 && tgl.compareTo(akhir) <= 0
                        && ("Semua".equals(jenis) || jenis.equals(e.getValue(3)))
                        && (kategori == null || kategori.equals(e.getValue(2)));
                }
            });
            refilter(arusKasTable);
        };
        btnTerapkan.addActionListener(e -> terapkan.run());
        btnReset.addActionListener(e -> {
            txtAwal.setText("2026-11-01");
            txtAkhir.setText("2026-12-31");
            cbJenis.setSelectedIndex(0);
            cbKategoriArus.setSelectedIndex(0);
            terapkan.run();
        });

        JPanel summary = transparent("fillx, insets 0, gapx 14", "[grow,fill][grow,fill][grow,fill][grow,fill]", "[]");
        summary.add(statCard("Total Kas Masuk (Kotor)", lblMasuk, "Sesuai filter periode", GREEN));
        summary.add(statCard("Total Biaya Admin", lblAdmin, "Potongan metode pembayaran", AMBER));
        summary.add(statCard("Total Kas Keluar", lblKeluar, "Operasional & hadiah", RED));
        summary.add(statCard("Arus Kas Bersih", lblBersih, "Masuk − Admin − Keluar", BLUE));
        arusKasTable.getRowSorter().addRowSorterListener(e -> refreshArusSummary(arusKasTable));
        refreshArusSummary(arusKasTable);

        JButton btnPdf = button("Ekspor PDF", RED);
        btnPdf.addActionListener(e -> JOptionPane.showMessageDialog(this,
            "Ekspor PDF Laporan Arus Kas disiapkan untuk tahap rilis.", "Ekspor PDF", JOptionPane.INFORMATION_MESSAGE));

        wrap.add(filter, "growx, wrap");
        wrap.add(summary, "growx, wrap");
        wrap.add(tableCard("Rekapitulasi Arus Kas Panitia",
            "Khusus Bendahara & Admin • Saldo berjalan dihitung kronologis dari seluruh transaksi", arusKasTable, btnPdf), "grow");
        return wrap;
    }

    private void loadArusKasFromApi() {
        ApiWorker.run(() -> JsonHelper.asObject(ApiClient.getInstance().get("/report/arus-kas")),
                data -> {
                    JsonArray items = JsonHelper.arrayProp(data, "items");
                    List<JsonObject> chronological = new ArrayList<>();
                    for (JsonElement el : items) {
                        chronological.add(el.getAsJsonObject());
                    }
                    Collections.reverse(chronological);

                    Set<String> kategoriSet = new LinkedHashSet<>();
                    arusKasModel.setRowCount(0);
                    long saldo = 0;
                    for (JsonObject o : chronological) {
                        long masuk = Math.round(JsonHelper.doubleVal(o, "kas_masuk"));
                        long admin = Math.round(JsonHelper.doubleVal(o, "biaya_admin"));
                        long keluar = Math.round(JsonHelper.doubleVal(o, "kas_keluar"));
                        long bersih = Math.round(JsonHelper.doubleVal(o, "nominal_bersih"));
                        saldo += bersih;
                        String kategori = JsonHelper.str(o, "nama_kategori");
                        kategoriSet.add(kategori);
                        arusKasModel.addRow(new Object[]{
                                JsonHelper.str(o, "tanggal") + " " + JsonHelper.str(o, "waktu"),
                                JsonHelper.str(o, "no_transaksi"),
                                kategori,
                                JsonHelper.str(o, "jenis"),
                                JsonHelper.str(o, "metode_pembayaran"),
                                masuk, admin, keluar, bersih, saldo
                        });
                    }
                    updateKategoriFilter(kategoriSet);
                    refreshArusSummary(arusKasTable);
                },
                error -> {
                    System.err.println("[ReportPanel] Gagal memuat laporan arus kas dari API: " + error.getMessage());
                    error.printStackTrace();
                    if (ErrorHandler.isEndpointMissing(error)) {
                        // Route /api/report/arus-kas belum ada: jangan blokir layar dengan popup
                        System.err.println("[ReportPanel] Endpoint GET /api/report/arus-kas belum tersedia (HTTP 404).");
                        lblMasuk.setText("-");
                        lblAdmin.setText("-");
                        lblKeluar.setText("-");
                        lblBersih.setText("-");
                    } else if (ErrorHandler.canUseSampleData(error)) {
                        if (arusKasModel.getRowCount() == 0) {
                            Set<String> kategoriSet = new LinkedHashSet<>();
                            populateArusKasSample(kategoriSet);
                            updateKategoriFilter(kategoriSet);
                            refreshArusSummary(arusKasTable);
                        }
                    } else {
                        JOptionPane.showMessageDialog(this, ErrorHandler.describe(error),
                                "Gagal Memuat Laporan Arus Kas", JOptionPane.ERROR_MESSAGE);
                    }
                });
    }

    private void populateArusKasSample(Set<String> kategoriSet) {
        arusKasModel.setRowCount(0);
        long saldo = 0;
        for (Object[] t : KasPanel.sampleTransaksi()) {
            long masuk = (Long) t[6], keluar = (Long) t[7], admin = (Long) t[8], bersih = (Long) t[9];
            saldo += bersih;
            arusKasModel.addRow(new Object[]{t[2], t[1], t[3], masuk > 0 ? "MASUK" : "KELUAR", t[4],
                masuk, admin, keluar, bersih, saldo});
            kategoriSet.add((String) t[3]);
        }
    }

    private void updateKategoriFilter(Set<String> kategoriSet) {
        if (cbKategoriArus != null) {
            Object prev = cbKategoriArus.getSelectedItem();
            cbKategoriArus.removeAllItems();
            cbKategoriArus.addItem("Semua Kategori");
            kategoriSet.forEach(cbKategoriArus::addItem);
            if (prev != null) {
                cbKategoriArus.setSelectedItem(prev);
            }
        }
    }

    private void refreshArusSummary(JTable table) {
        long masuk = 0, admin = 0, keluar = 0, bersih = 0;
        TableModel m = table.getModel();
        for (int i = 0; i < table.getRowCount(); i++) {
            int r = table.convertRowIndexToModel(i);
            masuk += (Long) m.getValueAt(r, 5);
            admin += (Long) m.getValueAt(r, 6);
            keluar += (Long) m.getValueAt(r, 7);
            bersih += (Long) m.getValueAt(r, 8);
        }
        lblMasuk.setText(rupiah(masuk));
        lblAdmin.setText(rupiah(admin));
        lblKeluar.setText(rupiah(keluar));
        lblBersih.setText(rupiah(bersih));
        lblBersih.setForeground(bersih < 0 ? RED : TEXT_DARK);
    }

    // =====================================================================
    // TAB 2 — LAPORAN KOMPETISI
    // =====================================================================
    private JPanel createKompetisiTab() {
        JPanel wrap = tabWrapper("[][][grow]");

        JPanel filter = card("fillx, insets 14 18 14 18, gapx 10", "[][260!]16[grow]", "[]");
        filter.add(new JLabel("Turnamen:"));
        filter.add(cbTurnamen, "growx");
        filter.add(label("Format: Liga & Playoffs • Top " + SLOT_PLAYOFFS + " lolos Playoffs", Font.PLAIN, 12, TEXT_MUTED));

        JPanel stats = transparent("fillx, insets 0, gapx 14", "[grow,fill][grow,fill][grow,fill][grow,fill]", "[]");
        stats.add(statCard("Jumlah Tim", lblJmlTim, "Tim pada klasemen", BLUE));
        stats.add(statCard("Total Pertandingan", lblJmlMatch, "Match tercatat", PURPLE));
        stats.add(statCard("Total Game Dimainkan", lblJmlGame, "Akumulasi game", AMBER));
        stats.add(statCard("Pemuncak Klasemen", lblPemuncak, "Unggulan #1 Playoffs", GREEN));

        JTable table = table(klasemenModel);
        render(table, centerRenderer(), 0, 2, 3, 4, 5, 6, 7, 9);
        render(table, textRenderer(
            v -> (Integer) v > 0 ? "+" + v : String.valueOf(v),
            SwingConstants.CENTER,
            v -> (Integer) v > 0 ? GREEN : (Integer) v < 0 ? RED : TEXT_DARK), 8);
        render(table, badgeRenderer(), 10);
        widths(table, 75, 170, 80, 55, 65, 60, 100, 90, 100, 55, 135);

        cbTurnamen.addActionListener(e -> loadKlasemen((String) cbTurnamen.getSelectedItem()));
        lblPemuncak.setFont(lblPemuncak.getFont().deriveFont(18f));
        if (Session.isOfflineMode()) {
            loadKlasemen(T_MLBB);
        }

        JButton btnPdf = button("Ekspor PDF", BLUE);
        btnPdf.addActionListener(e -> JOptionPane.showMessageDialog(this,
            "Ekspor PDF Laporan Kompetisi \"" + cbTurnamen.getSelectedItem() + "\" disiapkan untuk tahap rilis.",
            "Ekspor PDF", JOptionPane.INFORMATION_MESSAGE));

        wrap.add(filter, "growx, wrap");
        wrap.add(stats, "growx, wrap");
        wrap.add(tableCard("Klasemen Akhir Regular Season",
            "Urutan: Poin → Selisih Game → Game Menang • Status kelolosan fase Playoffs", table, btnPdf), "grow");
        return wrap;
    }

    private void loadKompetisiFromApi() {
        ApiWorker.run(() -> JsonHelper.asObject(ApiClient.getInstance().get("/report/kompetisi")),
                data -> {
                    apiKlasemenCache.clear();
                    for (JsonElement el : JsonHelper.arrayProp(data, "klasemen")) {
                        apiKlasemenCache.add(el.getAsJsonObject());
                    }
                    apiMatchCache.clear();
                    for (JsonElement el : JsonHelper.arrayProp(data, "pertandingan")) {
                        apiMatchCache.add(el.getAsJsonObject());
                    }
                    hasApiKompetisi = true;
                    Set<String> names = new LinkedHashSet<>();
                    for (JsonObject o : apiKlasemenCache) {
                        names.add(JsonHelper.str(o, "nama_turnamen"));
                    }
                    for (JsonObject o : apiMatchCache) {
                        names.add(JsonHelper.str(o, "nama_turnamen"));
                    }
                    if (!names.isEmpty()) {
                        Object prev = cbTurnamen.getSelectedItem();
                        cbTurnamen.removeAllItems();
                        names.forEach(cbTurnamen::addItem);
                        if (prev != null && names.contains(prev.toString())) {
                            cbTurnamen.setSelectedItem(prev);
                        }
                    }
                    loadKlasemen((String) cbTurnamen.getSelectedItem());
                },
                error -> {
                    System.err.println("[ReportPanel] Gagal memuat laporan kompetisi dari API: " + error.getMessage());
                    error.printStackTrace();
                    if (ErrorHandler.isEndpointMissing(error)) {
                        // Route /api/report/kompetisi belum ada: cukup log, tanpa popup
                        System.err.println("[ReportPanel] Endpoint GET /api/report/kompetisi belum tersedia (HTTP 404).");
                        hasApiKompetisi = false;
                        lblJmlTim.setText("-");
                        lblJmlMatch.setText("-");
                        lblJmlGame.setText("-");
                        lblPemuncak.setText("-");
                    } else if (ErrorHandler.canUseSampleData(error)) {
                        hasApiKompetisi = false;
                        loadKlasemen((String) cbTurnamen.getSelectedItem());
                    } else {
                        JOptionPane.showMessageDialog(this, ErrorHandler.describe(error),
                                "Gagal Memuat Laporan Kompetisi", JOptionPane.ERROR_MESSAGE);
                    }
                });
    }

    /** Hitung main, selisih game, poin, peringkat &amp; status dari data API atau sampel. */
    private void loadKlasemen(String turnamen) {
        if (turnamen == null) {
            return;
        }
        if (hasApiKompetisi) {
            List<Object[]> rows = new ArrayList<>();
            int topSlot = SLOT_PLAYOFFS;
            for (JsonObject o : apiKlasemenCache) {
                if (!turnamen.equals(JsonHelper.str(o, "nama_turnamen"))) {
                    continue;
                }
                topSlot = JsonHelper.intVal(o, "top_lolos_playoff", SLOT_PLAYOFFS);
                rows.add(new Object[]{
                        0,
                        JsonHelper.str(o, "nama_tim"),
                        JsonHelper.str(o, "singkatan_tim"),
                        JsonHelper.intVal(o, "main"),
                        JsonHelper.intVal(o, "menang"),
                        JsonHelper.intVal(o, "kalah"),
                        JsonHelper.intVal(o, "game_win"),
                        JsonHelper.intVal(o, "game_lose"),
                        JsonHelper.intVal(o, "net_game_win"),
                        JsonHelper.intVal(o, "poin"),
                        ""
                });
            }
            int matchCount = 0;
            int gameCount = 0;
            for (JsonObject m : apiMatchCache) {
                if (turnamen.equals(JsonHelper.str(m, "nama_turnamen"))) {
                    matchCount++;
                    gameCount += JsonHelper.intVal(m, "skor_a") + JsonHelper.intVal(m, "skor_b");
                }
            }
            klasemenModel.setRowCount(0);
            for (int i = 0; i < rows.size(); i++) {
                Object[] r = rows.get(i);
                r[0] = i + 1;
                r[10] = i < topSlot ? "LOLOS PLAYOFFS" : "ELIMINASI";
                klasemenModel.addRow(r);
            }
            lblJmlTim.setText(rows.size() + " Tim");
            lblJmlMatch.setText(matchCount + " Match");
            lblJmlGame.setText(gameCount + " Game");
            lblPemuncak.setText(rows.isEmpty() ? "-" : rows.get(0)[1] + " (" + rows.get(0)[9] + " poin)");
            return;
        }

        Object[][] src = T_VALORANT.equals(turnamen) ? KLASEMEN_VALORANT : KLASEMEN_MLBB;
        List<Object[]> rows = new ArrayList<>();
        int totalMatch = 0, totalGame = 0;
        for (Object[] s : src) {
            int w = (Integer) s[2], l = (Integer) s[3], gw = (Integer) s[4], gl = (Integer) s[5];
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

        klasemenModel.setRowCount(0);
        for (int i = 0; i < rows.size(); i++) {
            Object[] r = rows.get(i);
            r[0] = i + 1;
            r[10] = i < SLOT_PLAYOFFS ? "LOLOS PLAYOFFS" : "ELIMINASI";
            klasemenModel.addRow(r);
        }

        lblJmlTim.setText(rows.size() + " Tim");
        lblJmlMatch.setText(totalMatch + " Match");
        lblJmlGame.setText(totalGame + " Game");
        lblPemuncak.setText(rows.get(0)[1] + " (" + rows.get(0)[9] + " poin)");
    }
}
