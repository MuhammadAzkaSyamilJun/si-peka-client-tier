package com.sipeka.client.view;

import com.sipeka.client.controller.ReportController;
import com.sipeka.client.util.Session;
import net.miginfocom.swing.MigLayout;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableModel;
import java.awt.*;
import java.util.List;
import java.util.Set;

import static com.sipeka.client.view.UiKit.*;

/**
 * Modul 6 — View Report / Laporan (PIC: Azka).
 * <p>
 * Pure View (MVC): hanya membangun komponen Swing untuk 2 tab
 * (Laporan Arus Kas &amp; Laporan Kompetisi).
 * Seluruh pemanggilan API, SwingWorker, validasi filter, dan event listener
 * dikelola oleh {@link ReportController}.
 */
public class ReportPanel extends JPanel {
    private static final long serialVersionUID = 1L;

    public static final String T_MLBB = "Polindra Esports League S1 (MLBB)";
    public static final String T_VALORANT = "Polindra Valorant Cup 2026";
    public static final int SLOT_PLAYOFFS = 4;

    // ===== KPI Labels =====
    private final JLabel lblMasuk = statValue();
    private final JLabel lblAdmin = statValue();
    private final JLabel lblKeluar = statValue();
    private final JLabel lblBersih = statValue();

    private final JLabel lblJmlTim = statValue();
    private final JLabel lblJmlMatch = statValue();
    private final JLabel lblJmlGame = statValue();
    private final JLabel lblPemuncak = statValue();

    // ===== Komponen Tab 1: Laporan Arus Kas =====
    private DefaultTableModel arusKasModel;
    private JTable arusKasTable;
    private final JTextField txtArusAwal = field("2026-11-01", "yyyy-MM-dd");
    private final JTextField txtArusAkhir = field("2026-12-31", "yyyy-MM-dd");
    private final JComboBox<String> cbArusJenis = new JComboBox<>(new String[]{"Semua", "MASUK", "KELUAR"});
    private final JComboBox<String> cbArusKategori = new JComboBox<>(new String[]{"Semua Kategori"});
    private final JButton btnTerapkanFilter = button("Terapkan Filter", BLUE);
    private final JButton btnResetFilter = button("Reset", null);
    private final JButton btnExportArusPdf = button("Ekspor PDF", RED);

    // ===== Komponen Tab 2: Laporan Kompetisi =====
    private final DefaultTableModel klasemenModel = model(
            new String[]{"Peringkat", "Nama Tim", "Singkatan", "Main", "Menang", "Kalah",
                    "Game Menang", "Game Kalah", "Selisih Game", "Poin", "Status Fase"},
            new Class<?>[]{Integer.class, String.class, String.class, Integer.class, Integer.class, Integer.class,
                    Integer.class, Integer.class, Integer.class, Integer.class, String.class});
    private final JComboBox<String> cbTurnamen = new JComboBox<>(new String[]{T_MLBB, T_VALORANT});
    private final JButton btnExportKompetisiPdf = button("Ekspor PDF", BLUE);

    private final transient ReportController controller;

    public ReportPanel() {
        initializeUI();
        this.controller = new ReportController(this);
    }

    private void initializeUI() {
        setLayout(new MigLayout("fill, insets 20", "[grow]", "[grow]"));
        setBackground(CONTENT_BG);

        JTabbedPane tabs = UiKit.tabs();
        if (Session.hasAksesKas()) {
            tabs.addTab("Laporan Arus Kas", createArusKasTab());
        }
        tabs.addTab("Laporan Kompetisi", createKompetisiTab());
        add(tabs, "grow");
    }

    private JPanel createArusKasTab() {
        JPanel wrap = tabWrapper("[][][grow]");

        arusKasModel = model(
                new String[]{"Tanggal & Waktu", "No. Transaksi", "Kategori", "Jenis", "Metode",
                        "Kas Masuk", "Biaya Admin", "Kas Keluar", "Nominal Bersih", "Saldo Berjalan"},
                new Class<?>[]{String.class, String.class, String.class, String.class, String.class,
                        Long.class, Long.class, Long.class, Long.class, Long.class});

        arusKasTable = table(arusKasModel);
        render(arusKasTable, centerRenderer(), 0);
        render(arusKasTable, badgeRenderer(), 3);
        render(arusKasTable, rupiahRenderer(false), 5, 6, 7);
        render(arusKasTable, rupiahRenderer(true), 8, 9);
        widths(arusKasTable, 125, 150, 145, 85, 125, 105, 95, 100, 115, 120);

        JPanel filter = card("fillx, insets 14 18 14 18, gapx 8",
                "[][80:105]14[][80:105]14[][80:95]14[][120:180]16[][]push", "[]");
        filter.add(new JLabel("Periode:"));
        filter.add(txtArusAwal, "growx");
        filter.add(new JLabel("s.d."));
        filter.add(txtArusAkhir, "growx");
        filter.add(new JLabel("Jenis:"));
        filter.add(cbArusJenis, "growx");
        filter.add(new JLabel("Kategori:"));
        filter.add(cbArusKategori, "growx");
        filter.add(btnTerapkanFilter);
        filter.add(btnResetFilter);

        JPanel summary = transparent("fillx, insets 0, gapx 14", "[grow,fill][grow,fill][grow,fill][grow,fill]", "[]");
        summary.add(statCard("Total Kas Masuk (Kotor)", lblMasuk, "Sesuai filter periode", GREEN));
        summary.add(statCard("Total Biaya Admin", lblAdmin, "Potongan metode pembayaran", AMBER));
        summary.add(statCard("Total Kas Keluar", lblKeluar, "Operasional & hadiah", RED));
        summary.add(statCard("Arus Kas Bersih", lblBersih, "Masuk − Admin − Keluar", BLUE));

        wrap.add(filter, "growx, wrap");
        wrap.add(summary, "growx, wrap");
        wrap.add(tableCard("Rekapitulasi Arus Kas Panitia",
                "Khusus Bendahara & Admin • Saldo berjalan dihitung kronologis dari seluruh transaksi",
                arusKasTable, btnExportArusPdf), "grow");
        return wrap;
    }

    private JPanel createKompetisiTab() {
        JPanel wrap = tabWrapper("[][][grow]");

        JPanel filter = card("fillx, insets 14 18 14 18, gapx 10", "[][260!]16[grow]", "[]");
        filter.add(new JLabel("Turnamen:"));
        filter.add(cbTurnamen, "growx");
        filter.add(label("Format: Liga & Playoffs • Top " + SLOT_PLAYOFFS + " lolos Playoffs",
                Font.PLAIN, 12, TEXT_MUTED));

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

        lblPemuncak.setFont(lblPemuncak.getFont().deriveFont(18f));

        wrap.add(filter, "growx, wrap");
        wrap.add(stats, "growx, wrap");
        wrap.add(tableCard("Klasemen Akhir Regular Season",
                "Urutan: Poin → Selisih Game → Game Menang • Status kelolosan fase Playoffs",
                table, btnExportKompetisiPdf), "grow");
        return wrap;
    }

    // ===== Delegasi reload untuk pemanggil luar (MainFrame / Realtime) =====

    public void reload() {
        controller.reload();
    }

    public ReportController getController() {
        return controller;
    }

    public boolean hasArusKasTab() {
        return arusKasModel != null && arusKasTable != null;
    }

    // ===== Pembaruan tampilan (dipanggil oleh ReportController di EDT) =====

    public void setArusKasRows(List<Object[]> rows) {
        if (arusKasModel == null) {
            return;
        }
        arusKasModel.setRowCount(0);
        for (Object[] r : rows) {
            arusKasModel.addRow(r);
        }
    }

    public void updateKategoriFilter(Set<String> kategoriSet) {
        Object prev = cbArusKategori.getSelectedItem();
        cbArusKategori.removeAllItems();
        cbArusKategori.addItem("Semua Kategori");
        kategoriSet.forEach(cbArusKategori::addItem);
        if (prev != null) {
            cbArusKategori.setSelectedItem(prev);
        }
    }

    public void applyArusKasFilter(RowFilter<TableModel, Integer> filter) {
        if (arusKasTable != null) {
            arusKasTable.putClientProperty(EXTRA_FILTER, filter);
            refilter(arusKasTable);
        }
    }

    public void updateArusSummary(long masuk, long admin, long keluar, long bersih) {
        lblMasuk.setText(rupiah(masuk));
        lblAdmin.setText(rupiah(admin));
        lblKeluar.setText(rupiah(keluar));
        lblBersih.setText(rupiah(bersih));
        lblBersih.setForeground(bersih < 0 ? RED : TEXT_DARK);
    }

    public void clearArusSummary() {
        lblMasuk.setText("-");
        lblAdmin.setText("-");
        lblKeluar.setText("-");
        lblBersih.setText("-");
        lblBersih.setForeground(TEXT_DARK);
    }

    public void resetArusFilterInputs() {
        txtArusAwal.setText("2026-11-01");
        txtArusAkhir.setText("2026-12-31");
        cbArusJenis.setSelectedIndex(0);
        if (cbArusKategori.getItemCount() > 0) {
            cbArusKategori.setSelectedIndex(0);
        }
    }

    public void setTurnamenOptions(Set<String> names) {
        if (names.isEmpty()) {
            return;
        }
        Object prev = cbTurnamen.getSelectedItem();
        cbTurnamen.removeAllItems();
        names.forEach(cbTurnamen::addItem);
        if (prev != null && names.contains(prev.toString())) {
            cbTurnamen.setSelectedItem(prev);
        }
    }

    public void setKlasemenRows(List<Object[]> rows) {
        klasemenModel.setRowCount(0);
        for (Object[] r : rows) {
            klasemenModel.addRow(r);
        }
    }

    public void updateKompetisiStats(String jmlTim, String jmlMatch, String jmlGame, String pemuncak) {
        lblJmlTim.setText(jmlTim);
        lblJmlMatch.setText(jmlMatch);
        lblJmlGame.setText(jmlGame);
        lblPemuncak.setText(pemuncak);
    }

    public void clearKompetisiStats() {
        updateKompetisiStats("-", "-", "-", "-");
    }

    // ===== Dialog Helper =====

    public void showWarning(String message) {
        JOptionPane.showMessageDialog(this, message, "Peringatan", JOptionPane.WARNING_MESSAGE);
    }

    public void showInfo(String title, String message) {
        JOptionPane.showMessageDialog(this, message, title, JOptionPane.INFORMATION_MESSAGE);
    }

    public void showError(String title, String message) {
        JOptionPane.showMessageDialog(this, message, title, JOptionPane.ERROR_MESSAGE);
    }

    // ===== Getter Komponen & Input untuk Controller =====

    public JTable getArusKasTable() { return arusKasTable; }
    public String getArusAwalInput() { return txtArusAwal.getText(); }
    public String getArusAkhirInput() { return txtArusAkhir.getText(); }
    public String getArusJenisInput() { return (String) cbArusJenis.getSelectedItem(); }
    public int getArusKategoriSelectedIndex() { return cbArusKategori.getSelectedIndex(); }
    public String getArusKategoriInput() { return (String) cbArusKategori.getSelectedItem(); }

    public JButton getBtnTerapkanFilter() { return btnTerapkanFilter; }
    public JButton getBtnResetFilter() { return btnResetFilter; }
    public JButton getBtnExportArusPdf() { return btnExportArusPdf; }

    public JComboBox<String> getCbTurnamen() { return cbTurnamen; }
    public String getSelectedTurnamen() { return (String) cbTurnamen.getSelectedItem(); }
    public JButton getBtnExportKompetisiPdf() { return btnExportKompetisiPdf; }
}
