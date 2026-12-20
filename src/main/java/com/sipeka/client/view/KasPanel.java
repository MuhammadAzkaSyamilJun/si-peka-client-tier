package com.sipeka.client.view;

import com.sipeka.client.controller.KasController;
import com.sipeka.client.model.KasTransaksi;
import com.sipeka.client.model.KategoriKas;
import com.sipeka.client.model.MetodePembayaran;
import com.sipeka.client.model.ValidasiPembayaran;
import net.miginfocom.swing.MigLayout;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static com.sipeka.client.view.UiKit.*;

/**
 * Modul 5 — View Transaksi &amp; Kas (PIC: Azka).
 * <p>
 * Pure View (MVC): hanya membangun komponen Swing untuk 4 tab
 * (Metode Pembayaran, Kategori Kas, Validasi Pembayaran, Kas Transaksi).
 * Seluruh pemanggilan API, SwingWorker, validasi form, dan event listener
 * dikelola oleh {@link KasController}.
 */
public class KasPanel extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final long CONTOH_NOMINAL = 150_000;

    // ===== Table Models & Tables =====
    private final DefaultTableModel metodeModel = model(
            new String[]{"ID", "Nama Metode", "Beban Admin (%)", "Simulasi Biaya per Rp 150.000", "Status"},
            new Class<?>[]{Integer.class, String.class, Double.class, Long.class, String.class});
    private final DefaultTableModel kategoriModel = model(
            new String[]{"ID", "Nama Kategori", "Jenis", "Keterangan", "Jumlah Transaksi"},
            new Class<?>[]{Integer.class, String.class, String.class, String.class, Integer.class});
    private final DefaultTableModel validasiModel = model(
            new String[]{"ID", "No. Pembayaran", "Nama Tim", "Cabang", "Metode", "Tanggal Bayar", "Nominal", "Status", "Validator"},
            new Class<?>[]{Integer.class, String.class, String.class, String.class, String.class, String.class, Long.class, String.class, String.class});
    private final DefaultTableModel kasModel = model(
            new String[]{"ID", "No. Transaksi", "Tanggal & Waktu", "Kategori", "Metode",
                    "Keterangan", "Kas Masuk", "Kas Keluar", "Biaya Admin", "Nominal Bersih"},
            new Class<?>[]{Integer.class, String.class, String.class, String.class, String.class,
                    String.class, Long.class, Long.class, Long.class, Long.class});

    private JTable metodeTable;
    private JTable kategoriTable;
    private JTable validasiTable;
    private JTable kasTable;

    // ===== Komponen Tab 1: Metode Pembayaran =====
    private final JTextField txtMetodeNama = field("", "Contoh: Virtual Account BNI");
    private final JSpinner spMetodePersen = new JSpinner(new SpinnerNumberModel(0.0, 0.0, 10.0, 0.05));
    private final JComboBox<String> cbMetodeStatus = new JComboBox<>(new String[]{"AKTIF", "NONAKTIF"});
    private final JButton btnTambahMetode = button("Tambah", BLUE);
    private final JButton btnHapusMetode = button("Hapus", null);

    // ===== Komponen Tab 2: Kategori Kas =====
    private final JTextField txtKategoriNama = field("", "Contoh: Merchandise");
    private final JComboBox<String> cbKategoriJenis = new JComboBox<>(new String[]{"MASUK", "KELUAR"});
    private final JTextField txtKategoriKet = field("", "Keterangan singkat kategori");
    private final JButton btnTambahKategori = button("Tambah", BLUE);
    private final JButton btnHapusKategori = button("Hapus", null);

    // ===== Komponen Tab 3: Validasi Pembayaran =====
    private final JLabel lblValTotal = statValue();
    private final JLabel lblValOk = statValue();
    private final JLabel lblValWait = statValue();
    private final JLabel lblValReject = statValue();
    private final JButton btnValidasi = button("Validasi Pembayaran", GREEN);
    private final JButton btnTolak = button("Tolak", RED);

    // ===== Komponen Tab 4: Kas Transaksi =====
    private final JLabel lblKasMasuk = statValue();
    private final JLabel lblKasKeluar = statValue();
    private final JLabel lblKasSaldo = statValue();
    private final JTextField txtKasTanggal = field(LocalDate.now().toString(), "yyyy-MM-dd");
    private final JComboBox<String> cbKasKategori = new JComboBox<>();
    private final JComboBox<String> cbKasMetode = new JComboBox<>();
    private final JTextField txtKasKet = field("", "Contoh: Registrasi tim Delta Squad (MLBB)");
    private final JTextField txtKasNominal = field("", "150000");
    private final JButton btnSimpanKas = button("Simpan Transaksi", GREEN);
    private final JButton btnHapusKas = button("Hapus", null);

    private final transient KasController controller;

    public KasPanel() {
        initializeUI();
        this.controller = new KasController(this);
    }

    private void initializeUI() {
        setLayout(new MigLayout("fill, insets 20", "[grow]", "[grow]"));
        setBackground(CONTENT_BG);

        JTabbedPane tabs = UiKit.tabs();
        tabs.addTab("Metode Pembayaran", createMetodeTab());
        tabs.addTab("Kategori Kas", createKategoriTab());
        tabs.addTab("Validasi Pembayaran", createValidasiTab());
        tabs.addTab("Kas Transaksi", createKasTransaksiTab());
        add(tabs, "grow");
    }

    private JPanel createMetodeTab() {
        JPanel wrap = tabWrapper("[][grow]");
        spMetodePersen.setEditor(new JSpinner.NumberEditor(spMetodePersen, "0.00"));

        JPanel form = card("fillx, insets 14 18 14 18, gapx 10",
                "[pref!][0::, grow, fill]14[pref!][105:120:135, fill]14[pref!][125:140:155, fill]16[pref!][pref!]",
                "[center]");
        form.add(new JLabel("Nama Metode:"));
        form.add(txtMetodeNama, "h 36!");
        form.add(new JLabel("Beban Admin (%):"));
        form.add(spMetodePersen, "h 36!");
        form.add(new JLabel("Status:"));
        form.add(cbMetodeStatus, "h 36!");
        form.add(btnTambahMetode, "h 36!");
        form.add(btnHapusMetode, "h 36!");

        metodeTable = table(metodeModel);
        render(metodeTable, centerRenderer(), 0);
        render(metodeTable, textRenderer(v -> persen(((Number) v).doubleValue()), SwingConstants.CENTER, null), 2);
        render(metodeTable, rupiahRenderer(false), 3);
        render(metodeTable, badgeRenderer(), 4);
        widths(metodeTable, 50, 260, 130, 220, 110);

        wrap.add(form, "growx, wrap");
        wrap.add(tableCard("Daftar Metode Pembayaran",
                "Beban admin (%) otomatis dipotong dari setiap kas masuk sesuai metode yang dipilih", metodeTable), "grow");
        return wrap;
    }

    private JPanel createKategoriTab() {
        JPanel wrap = tabWrapper("[][grow]");

        JPanel form = card("fillx, insets 14 18 14 18, gapx 10",
                "[pref!][140::, grow, fill]14[pref!][115:130:145, fill]14[pref!][160::, grow, fill]16[pref!][pref!]",
                "[center]");
        form.add(new JLabel("Nama Kategori:"));
        form.add(txtKategoriNama, "h 36!");
        form.add(new JLabel("Jenis:"));
        form.add(cbKategoriJenis, "h 36!");
        form.add(new JLabel("Keterangan:"));
        form.add(txtKategoriKet, "h 36!");
        form.add(btnTambahKategori, "h 36!");
        form.add(btnHapusKategori, "h 36!");

        kategoriTable = table(kategoriModel);
        render(kategoriTable, centerRenderer(), 0, 4);
        render(kategoriTable, badgeRenderer(), 2);
        widths(kategoriTable, 50, 210, 100, 340, 130);

        wrap.add(form, "growx, wrap");
        wrap.add(tableCard("Daftar Kategori Kas",
                "Jenis MASUK menambah saldo, jenis KELUAR mengurangi saldo kas panitia", kategoriTable), "grow");
        return wrap;
    }

    private JPanel createValidasiTab() {
        JPanel wrap = tabWrapper("[][][grow]");

        JPanel stats = transparent("fillx, insets 0, gapx 14",
                "[0::, grow, fill, sg kpi][0::, grow, fill, sg kpi][0::, grow, fill, sg kpi][0::, grow, fill, sg kpi]", "[]");
        stats.add(statCard("Total Pengajuan", lblValTotal, "Bukti pembayaran registrasi", BLUE));
        stats.add(statCard("Tervalidasi", lblValOk, "Status tim otomatis LUNAS", GREEN));
        stats.add(statCard("Menunggu Validasi", lblValWait, "Perlu dicek bendahara", AMBER));
        stats.add(statCard("Ditolak", lblValReject, "Bukti bayar tidak valid", RED));

        validasiTable = table(validasiModel);
        render(validasiTable, centerRenderer(), 0, 3, 5);
        render(validasiTable, rupiahRenderer(false), 6);
        render(validasiTable, badgeRenderer(), 7);
        widths(validasiTable, 45, 150, 160, 80, 150, 110, 110, 125, 100);

        JPanel action = card("fillx, insets 12 18 12 18, gapx 12", "[0::, grow, fill][pref!][pref!]", "[center]");
        action.add(label("Pilih baris PENDING/MENUNGGU lalu klik Validasi: tim otomatis LUNAS & kas masuk tercatat.",
                Font.PLAIN, 12, TEXT_MUTED), "growx, wmin 0");
        action.add(btnValidasi, "h 36!");
        action.add(btnTolak, "h 36!");

        wrap.add(stats, "growx, wrap");
        wrap.add(action, "growx, wrap");
        wrap.add(tableCard("Daftar Validasi Pembayaran",
                "Biaya registrasi: MLBB Rp 150.000 • Valorant Rp 200.000 per tim", validasiTable), "grow");
        return wrap;
    }

    private JPanel createKasTransaksiTab() {
        JPanel wrap = tabWrapper("[][][grow]");

        JPanel stats = transparent("fillx, insets 0, gapx 14",
                "[0::, grow, fill, sg kpi][0::, grow, fill, sg kpi][0::, grow, fill, sg kpi]", "[]");
        stats.add(statCard("Total Kas Masuk", lblKasMasuk, "Registrasi, sponsorship & saldo awal", GREEN));
        stats.add(statCard("Total Kas Keluar + Biaya Admin", lblKasKeluar, "Operasional, hadiah & potongan admin", RED));
        stats.add(statCard("Saldo Kas Bersih", lblKasSaldo, "Khusus panitia (akses kas)", BLUE));

        JPanel form = card("fillx, insets 16 18 16 18, gapx 12, gapy 10",
                "[pref!][0::, grow, fill]14[pref!][0::, grow, fill]14[pref!][0::, grow, fill]",
                "[center][center][center]");
        form.add(new JLabel("Tanggal:"));
        form.add(txtKasTanggal, "h 36!");
        form.add(new JLabel("Kategori:"));
        form.add(cbKasKategori, "h 36!");
        form.add(new JLabel("Metode:"));
        form.add(cbKasMetode, "h 36!, wrap");
        form.add(new JLabel("Keterangan:"));
        form.add(txtKasKet, "span 3, h 36!");
        form.add(new JLabel("Nominal (Rp):"));
        form.add(txtKasNominal, "h 36!, wrap");
        form.add(btnSimpanKas, "span 6, split 2, alignx right, h 36!");
        form.add(btnHapusKas, "h 36!");

        kasTable = table(kasModel);
        render(kasTable, centerRenderer(), 0, 2);
        render(kasTable, rupiahRenderer(false), 6, 7, 8);
        render(kasTable, rupiahRenderer(true), 9);
        widths(kasTable, 40, 170, 135, 160, 150, 290, 110, 105, 100, 120);

        wrap.add(stats, "growx, wrap");
        wrap.add(form, "growx, wrap");
        wrap.add(tableCard("Buku Kas Transaksi",
                "Nominal Bersih = Kas Masuk − Biaya Admin − Kas Keluar", kasTable), "grow");
        return wrap;
    }

    // ===== Delegasi reload untuk pemanggil luar (MainFrame / Realtime) =====

    public void reload() {
        controller.reload();
    }

    public KasController getController() {
        return controller;
    }

    // ===== Pembaruan tampilan (dipanggil oleh KasController di EDT) =====

    public void setMetodeRows(List<MetodePembayaran> items) {
        metodeModel.setRowCount(0);
        Object prevMetode = cbKasMetode.getSelectedItem();
        cbKasMetode.removeAllItems();
        for (MetodePembayaran m : items) {
            long simulasi = Math.round(CONTOH_NOMINAL * m.getBebanPersen() / 100.0);
            metodeModel.addRow(new Object[]{m.getId(), m.getKeterangan(), m.getBebanPersen(), simulasi, m.getStatusLabel()});
            if (m.isActive()) {
                cbKasMetode.addItem(m.getKeterangan());
            }
        }
        if (prevMetode != null) {
            cbKasMetode.setSelectedItem(prevMetode);
        }
    }

    public void setKategoriRows(List<KategoriKas> items, Map<String, Integer> usageCounts) {
        kategoriModel.setRowCount(0);
        Object prevKategori = cbKasKategori.getSelectedItem();
        cbKasKategori.removeAllItems();
        for (KategoriKas k : items) {
            int count = usageCounts.getOrDefault(k.getNamaKategori(), 0);
            kategoriModel.addRow(new Object[]{k.getId(), k.getNamaKategori(), k.getJenis(), k.getKeterangan(), count});
            cbKasKategori.addItem(k.getNamaKategori());
        }
        if (prevKategori != null) {
            cbKasKategori.setSelectedItem(prevKategori);
        }
    }

    public void setValidasiRows(List<ValidasiPembayaran> items) {
        validasiModel.setRowCount(0);
        for (ValidasiPembayaran v : items) {
            validasiModel.addRow(new Object[]{
                    v.getId(),
                    v.getNoPembayaran(),
                    v.getNamaTim(),
                    v.getCabangGame(),
                    v.getMetodeBayar(),
                    v.getTanggalBayar(),
                    Math.round(v.getNominal()),
                    v.getStatusValidasi(),
                    v.getValidator()
            });
        }
    }

    public void setKasRows(List<KasTransaksi> items) {
        kasModel.setRowCount(0);
        for (KasTransaksi t : items) {
            kasModel.addRow(new Object[]{
                    t.getId(),
                    t.getNoTransaksi(),
                    t.getTanggalWaktu(),
                    t.getNamaKategori(),
                    t.getMetodePembayaran(),
                    t.getKeterangan(),
                    Math.round(t.getKasMasuk()),
                    Math.round(t.getKasKeluar()),
                    Math.round(t.getBiayaAdmin()),
                    Math.round(t.getNominalBersih())
            });
        }
    }

    public void updateValidasiStats(int total, int tervalidasi, int menunggu, int ditolak) {
        lblValTotal.setText(total + " Pengajuan");
        lblValOk.setText(tervalidasi + " Tim");
        lblValWait.setText(menunggu + " Tim");
        lblValReject.setText(ditolak + " Tim");
    }

    public void updateKasStats(long totalMasuk, long totalKeluarPlusAdmin, long saldoBersih) {
        lblKasMasuk.setText(rupiah(totalMasuk));
        lblKasKeluar.setText(rupiah(totalKeluarPlusAdmin));
        lblKasSaldo.setText(rupiah(saldoBersih));
        lblKasSaldo.setForeground(saldoBersih < 0 ? RED : TEXT_DARK);
    }

    public void clearMetodeForm() {
        txtMetodeNama.setText("");
        spMetodePersen.setValue(0.0);
    }

    public void clearKategoriForm() {
        txtKategoriNama.setText("");
        txtKategoriKet.setText("");
    }

    public void clearKasForm() {
        txtKasKet.setText("");
        txtKasNominal.setText("");
    }

    // ===== Dialog Helper =====

    public void showWarning(String message) {
        JOptionPane.showMessageDialog(this, message, "Peringatan", JOptionPane.WARNING_MESSAGE);
    }

    public void showInfo(String title, String message) {
        JOptionPane.showMessageDialog(this, message, title, JOptionPane.INFORMATION_MESSAGE);
    }

    public boolean confirmAction(String title, String message) {
        return JOptionPane.showConfirmDialog(this, message, title,
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE) == JOptionPane.YES_OPTION;
    }

    // ===== Seleksi Baris Tabel (indeks model) =====

    public int getSelectedMetodeModelRow() {
        return selectedModelRow(metodeTable);
    }

    public int getSelectedKategoriModelRow() {
        return selectedModelRow(kategoriTable);
    }

    public int getSelectedValidasiModelRow() {
        return selectedModelRow(validasiTable);
    }

    public int getSelectedKasModelRow() {
        return selectedModelRow(kasTable);
    }

    private static int selectedModelRow(JTable table) {
        int viewRow = table != null ? table.getSelectedRow() : -1;
        return viewRow >= 0 ? table.convertRowIndexToModel(viewRow) : -1;
    }

    // ===== Getter Input Form =====

    public String getMetodeNamaInput() { return txtMetodeNama.getText(); }
    public double getMetodePersenInput() { return ((Number) spMetodePersen.getValue()).doubleValue(); }
    public String getMetodeStatusInput() { return (String) cbMetodeStatus.getSelectedItem(); }

    public String getKategoriNamaInput() { return txtKategoriNama.getText(); }
    public String getKategoriJenisInput() { return (String) cbKategoriJenis.getSelectedItem(); }
    public String getKategoriKetInput() { return txtKategoriKet.getText(); }

    public String getKasTanggalInput() { return txtKasTanggal.getText(); }
    public String getKasKategoriInput() { return (String) cbKasKategori.getSelectedItem(); }
    public String getKasMetodeInput() { return (String) cbKasMetode.getSelectedItem(); }
    public String getKasKetInput() { return txtKasKet.getText(); }
    public String getKasNominalInput() { return txtKasNominal.getText(); }

    // ===== Getter Tombol untuk Listener Controller =====

    public JButton getBtnTambahMetode() { return btnTambahMetode; }
    public JButton getBtnHapusMetode() { return btnHapusMetode; }
    public JButton getBtnTambahKategori() { return btnTambahKategori; }
    public JButton getBtnHapusKategori() { return btnHapusKategori; }
    public JButton getBtnValidasi() { return btnValidasi; }
    public JButton getBtnTolak() { return btnTolak; }
    public JButton getBtnSimpanKas() { return btnSimpanKas; }
    public JButton getBtnHapusKas() { return btnHapusKas; }
}
