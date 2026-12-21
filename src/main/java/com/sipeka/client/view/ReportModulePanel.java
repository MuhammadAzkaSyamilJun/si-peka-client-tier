package com.sipeka.client.view;

import com.formdev.flatlaf.FlatClientProperties;
import net.miginfocom.swing.MigLayout;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;

public class ReportModulePanel extends JPanel {
    private static final Color CONTENT_BG  = new Color(0xF1, 0xF5, 0xF9);
    private static final Color CARD_BG     = Color.WHITE;
    private static final Color TEXT_DARK   = new Color(0x0F, 0x17, 0x2A);
    private static final Color ACCENT_BLUE = new Color(0x25, 0x63, 0xEB);

    public ReportModulePanel() {
        setLayout(new MigLayout("fill, insets 20", "[grow]", "[grow]"));
        setBackground(CONTENT_BG);

        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(new Font("Segoe UI", Font.BOLD, 13));

        tabs.addTab("Laporan Arus Kas", createLaporanArusKasTab());
        tabs.addTab("Laporan Kompetisi", createLaporanKompetisiTab());

        add(tabs, "grow");
    }

    private JPanel createLaporanArusKasTab() {
        JPanel wrapper = new JPanel(new MigLayout("fill, insets 16, gapy 14", "[grow]", "[][][grow]"));
        wrapper.setBackground(CONTENT_BG);

        // Bar Filter & Tombol Cetak PDF
        JPanel top = new JPanel(new MigLayout("fillx, insets 14 18 14 18, gapx 12", "[][130!][][130!][grow][]", "[]"));
        top.setBackground(CARD_BG);
        top.putClientProperty(FlatClientProperties.STYLE, "arc: 12");

        top.add(new JLabel("Periode Awal:"));
        top.add(new JTextField("2026-11-01"), "growx");
        top.add(new JLabel("Periode Akhir:"));
        top.add(new JTextField("2026-12-08"), "growx");
        top.add(new JLabel());

        JButton btnExport = new JButton("Ekspor PDF (OpenPDF)");
        btnExport.setBackground(new Color(0xDC, 0x26, 0x26));
        btnExport.setForeground(Color.WHITE);
        btnExport.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnExport.addActionListener(e -> JOptionPane.showMessageDialog(this, "Fitur ekspor PDF Laporan Arus Kas disiapkan untuk Tahap 7."));
        top.add(btnExport);
        wrapper.add(top, "growx, wrap");

        // Kartu Ringkasan Keuangan
        JPanel summary = new JPanel(new MigLayout("fillx, insets 0, gapx 14", "[grow,fill][grow,fill][grow,fill]", "[]"));
        summary.setOpaque(false);
        summary.add(createSummaryBox("Total Kas Masuk (Kotor)", "Rp 2.100.000", new Color(0x05, 0x96, 0x69)));
        summary.add(createSummaryBox("Total Biaya Admin & Kas Keluar", "Rp 352.100", new Color(0xDC, 0x26, 0x26)));
        summary.add(createSummaryBox("Saldo Akhir Bersih Panitia", "Rp 1.747.900", ACCENT_BLUE));
        wrapper.add(summary, "growx, wrap");

        // Tabel Rekapitulasi Arus Kas
        JPanel tableCard = new JPanel(new MigLayout("fill, insets 14", "[grow]", "[][grow]"));
        tableCard.setBackground(CARD_BG);
        tableCard.putClientProperty(FlatClientProperties.STYLE, "arc: 12");

        JLabel lbl = new JLabel("Sub-Modul: Laporan Arus Kas (Khusus Bendahara & Admin)");
        lbl.setFont(new Font("Segoe UI", Font.BOLD, 14));
        lbl.setForeground(TEXT_DARK);
        tableCard.add(lbl, "wrap");

        String[] cols = {"Tanggal", "No. Transaksi", "Kategori", "Metode", "Kas Masuk", "Biaya Admin", "Kas Keluar", "Nominal Bersih"};
        Object[][] rows = {
            {"2026-11-01", "KAS-IN-20261101-001", "Saldo Awal Kas", "Transfer Bank", "1.500.000", "0", "0", "1.500.000"},
            {"2026-11-05", "KAS-IN-20261105-002", "Registrasi Tim", "QRIS", "150.000", "1.050", "0", "148.950"},
            {"2026-11-05", "KAS-IN-20261105-003", "Registrasi Tim", "Transfer Bank", "150.000", "0", "0", "150.000"},
            {"2026-11-06", "KAS-IN-20261106-004", "Registrasi Tim", "Tunai", "150.000", "0", "0", "150.000"},
            {"2026-11-06", "KAS-IN-20261106-005", "Registrasi Tim", "QRIS", "150.000", "1.050", "0", "148.950"},
            {"2026-11-10", "KAS-OUT-20261110-001", "Operasional", "Tunai", "0", "0", "350.000", "-350.000"}
        };
        JTable table = new JTable(new DefaultTableModel(rows, cols) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        });
        table.setRowHeight(28);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        table.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));
        tableCard.add(new JScrollPane(table), "grow");
        wrapper.add(tableCard, "grow");

        return wrapper;
    }

    private JPanel createLaporanKompetisiTab() {
        JPanel wrapper = new JPanel(new MigLayout("fill, insets 16, gapy 14", "[grow]", "[][grow]"));
        wrapper.setBackground(CONTENT_BG);

        JPanel top = new JPanel(new MigLayout("fillx, insets 14 18 14 18, gapx 12", "[][240!][grow][]", "[]"));
        top.setBackground(CARD_BG);
        top.putClientProperty(FlatClientProperties.STYLE, "arc: 12");

        top.add(new JLabel("Pilih Turnamen:"));
        top.add(new JComboBox<>(new String[]{"Polindra Esports League S1 (MLBB)", "Polindra Valorant Cup 2026"}), "growx");
        top.add(new JLabel());

        JButton btnExport = new JButton("Ekspor Rekap Kompetisi PDF");
        btnExport.setBackground(ACCENT_BLUE);
        btnExport.setForeground(Color.WHITE);
        btnExport.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnExport.addActionListener(e -> JOptionPane.showMessageDialog(this, "Fitur ekspor PDF Laporan Kompetisi disiapkan untuk Tahap 7."));
        top.add(btnExport);
        wrapper.add(top, "growx, wrap");

        JPanel tableCard = new JPanel(new MigLayout("fill, insets 14", "[grow]", "[][grow]"));
        tableCard.setBackground(CARD_BG);
        tableCard.putClientProperty(FlatClientProperties.STYLE, "arc: 12");

        JLabel lbl = new JLabel("Sub-Modul: Laporan Kompetisi (Klasemen Akhir & Status Kelolosan Playoffs)");
        lbl.setFont(new Font("Segoe UI", Font.BOLD, 14));
        lbl.setForeground(TEXT_DARK);
        tableCard.add(lbl, "wrap");

        String[] cols = {"Peringkat", "Nama Tim", "Singkatan", "Main", "Menang", "Kalah", "Game Win", "Game Lose", "Net Game", "Poin", "Status Fase"};
        Object[][] rows = {
            {1, "Polindra Phoenix", "PLX", 3, 3, 0, 6, 1, "+5", 9, "LOLOS PLAYOFFS"},
            {2, "Indramayu Garuda", "IDG", 3, 2, 1, 5, 3, "+2", 6, "LOLOS PLAYOFFS"},
            {3, "Cyber Pantura", "CYP", 3, 1, 2, 3, 4, "-1", 3, "LOLOS PLAYOFFS"},
            {4, "Cimanuk Esports", "CMK", 3, 0, 3, 0, 6, "-6", 0, "ELIMINASI"}
        };
        JTable table = new JTable(new DefaultTableModel(rows, cols) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        });
        table.setRowHeight(30);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        table.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));
        tableCard.add(new JScrollPane(table), "grow");
        wrapper.add(tableCard, "grow");

        return wrapper;
    }

    private JPanel createSummaryBox(String label, String value, Color accent) {
        JPanel box = new JPanel(new MigLayout("wrap 1, insets 14 18 14 18, gapy 4"));
        box.setBackground(CARD_BG);
        box.putClientProperty(FlatClientProperties.STYLE, "arc: 12");
        box.setBorder(BorderFactory.createMatteBorder(0, 4, 0, 0, accent));
        JLabel l1 = new JLabel(label);
        l1.setFont(new Font("Segoe UI", Font.BOLD, 12));
        l1.setForeground(new Color(0x64, 0x74, 0x8B));
        JLabel l2 = new JLabel(value);
        l2.setFont(new Font("Segoe UI", Font.BOLD, 18));
        l2.setForeground(TEXT_DARK);
        box.add(l1);
        box.add(l2);
        return box;
    }
}