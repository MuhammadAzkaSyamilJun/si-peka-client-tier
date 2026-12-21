package com.sipeka.client.view;

import com.formdev.flatlaf.FlatClientProperties;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.sipeka.client.api.ApiClient;
import com.sipeka.client.api.JsonHelper;
import com.sipeka.client.worker.ApiWorker;
import net.miginfocom.swing.MigLayout;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;

public class KasModulePanel extends JPanel {
    private static final Color CONTENT_BG = new Color(0xF1, 0xF5, 0xF9);
    private static final Color CARD_BG    = Color.WHITE;
    private static final Color TEXT_DARK  = new Color(0x0F, 0x17, 0x2A);
    private static final Color ACCENT_BLUE = new Color(0x25, 0x63, 0xEB);

    private DefaultTableModel kasTableModel;
    private JLabel lblApiStatus;

    public KasModulePanel() {
        setLayout(new MigLayout("fill, insets 20", "[grow]", "[grow]"));
        setBackground(CONTENT_BG);

        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(new Font("Segoe UI", Font.BOLD, 13));

        tabs.addTab("Metode Pembayaran", createMetodePembayaranTab());
        tabs.addTab("Kategori Kas", createKategoriKasTab());
        tabs.addTab("Validasi Pembayaran", createValidasiPembayaranTab());
        tabs.addTab("Kas Transaksi", createKasTransaksiTab());

        add(tabs, "grow");
    }

    private JPanel createMetodePembayaranTab() {
        String[] cols = {"ID", "Keterangan Metode", "Beban Admin (%)"};
        Object[][] rows = {
            {1, "Tunai / Cash Panitia", "0.00%"},
            {2, "QRIS All Payment", "0.70%"},
            {3, "Transfer Bank BCA / BRI", "0.00%"},
            {4, "E-Wallet Dana / GoPay", "1.50%"}
        };
        return buildCrudMockupPanel(
            "Sub-Modul: Metode Pembayaran",
            new String[]{"Keterangan Metode:", "Beban Persen (%):"},
            new String[]{"Contoh: QRIS / Transfer Bank", "0.70"},
            cols, rows
        );
    }

    private JPanel createKategoriKasTab() {
        String[] cols = {"ID", "Nama Kategori", "Jenis", "Keterangan"};
        Object[][] rows = {
            {1, "Biaya Registrasi Tim", "MASUK", "Pemasukan uang pendaftaran turnamen"},
            {2, "Sponsorship & Donasi", "MASUK", "Dana sponsor acara esports kampus"},
            {3, "Saldo Awal Kas", "MASUK", "Modal kas awal kepanitiaan"},
            {4, "Prize Pool & Hadiah", "KELUAR", "Distribusi hadiah juara turnamen"},
            {5, "Operasional & Produksi", "KELUAR", "Konsumsi, kabel LAN, dan sewa alat"}
        };
        return buildCrudMockupPanel(
            "Sub-Modul: Kategori Kas",
            new String[]{"Nama Kategori:", "Jenis (MASUK/KELUAR):", "Keterangan:"},
            new String[]{"Contoh: Sponsorship", "MASUK", "Keterangan singkat"},
            cols, rows
        );
    }

    private JPanel createValidasiPembayaranTab() {
        String[] cols = {"ID", "No. Pembayaran", "Nama Tim", "Metode", "Tanggal Bayar", "Nominal (Rp)", "Status Validasi", "Validator"};
        Object[][] rows = {
            {1, "PAY-20261105-001", "Polindra Phoenix (MLBB)", "QRIS All Payment", "2026-11-05", "150.000", "TERVALIDASI", "Bendahara"},
            {2, "PAY-20261105-002", "Indramayu Garuda (MLBB)", "Transfer Bank", "2026-11-05", "150.000", "TERVALIDASI", "Bendahara"},
            {3, "PAY-20261106-003", "Cyber Pantura (MLBB)", "Tunai / Cash", "2026-11-06", "150.000", "TERVALIDASI", "Bendahara"},
            {4, "PAY-20261107-004", "Cimanuk Esports (MLBB)", "QRIS All Payment", "2026-11-07", "150.000", "MENUNGGU", "-"}
        };
        JPanel panel = buildCrudMockupPanel(
            "Sub-Modul: Validasi Pembayaran (Otomatis Update Status Lunas Tim)",
            new String[]{"No. Pembayaran:", "ID Tim / Nama Tim:", "Nominal (Rp):"},
            new String[]{"PAY-20261207-005", "Delta Squad", "150000"},
            cols, rows
        );
        return panel;
    }

    private JPanel createKasTransaksiTab() {
        JPanel wrapper = new JPanel(new MigLayout("fill, insets 16, gapy 14", "[grow]", "[][][grow]"));
        wrapper.setBackground(CONTENT_BG);

        // Header & Tombol Muat Ulang API
        JPanel header = new JPanel(new MigLayout("fillx, insets 14 18 14 18", "[grow][][]", "[]"));
        header.setBackground(CARD_BG);
        header.putClientProperty(FlatClientProperties.STYLE, "arc: 12");

        JLabel title = new JLabel("Sub-Modul: Kas Transaksi (Terhubung REST API PHP)");
        title.setFont(new Font("Segoe UI", Font.BOLD, 15));
        title.setForeground(TEXT_DARK);

        lblApiStatus = new JLabel("Status API: Menunggu koneksi...");
        lblApiStatus.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblApiStatus.setForeground(new Color(0x64, 0x74, 0x8B));

        JButton btnRefresh = new JButton("Muat Data dari API (/api/kas)");
        btnRefresh.setBackground(ACCENT_BLUE);
        btnRefresh.setForeground(Color.WHITE);
        btnRefresh.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btnRefresh.addActionListener(e -> loadKasFromApi());

        header.add(title, "growx");
        header.add(lblApiStatus, "gapright 12");
        header.add(btnRefresh);
        wrapper.add(header, "growx, wrap");

        // Form Input Cepat
        JPanel form = new JPanel(new MigLayout("fillx, insets 14 18 14 18, gapx 10", "[][grow][][grow][][grow][]", "[]"));
        form.setBackground(CARD_BG);
        form.putClientProperty(FlatClientProperties.STYLE, "arc: 12");
        form.add(new JLabel("No. Transaksi:"));
        form.add(new JTextField("KAS-IN-20261207-006"), "growx");
        form.add(new JLabel("Keterangan:"));
        form.add(new JTextField("Pemasukan Registrasi Tim"), "growx");
        form.add(new JLabel("Kas Masuk (Rp):"));
        form.add(new JTextField("150000"), "growx");
        JButton btnSimpan = new JButton("Simpan Transaksi");
        btnSimpan.setBackground(new Color(0x05, 0x96, 0x69));
        btnSimpan.setForeground(Color.WHITE);
        btnSimpan.addActionListener(e -> JOptionPane.showMessageDialog(this, "Simulasi simpan transaksi kas berhasil!"));
        form.add(btnSimpan);
        wrapper.add(form, "growx, wrap");

        // Tabel Data Kas Transaksi
        JPanel tableCard = new JPanel(new MigLayout("fill, insets 14", "[grow]", "[grow]"));
        tableCard.setBackground(CARD_BG);
        tableCard.putClientProperty(FlatClientProperties.STYLE, "arc: 12");

        String[] cols = {"ID", "No. Transaksi", "Tanggal", "Waktu", "Kategori", "Metode", "Keterangan", "Kas Masuk", "Kas Keluar", "Biaya Admin", "Nominal Bersih"};
        kasTableModel = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable table = new JTable(kasTableModel);
        table.setRowHeight(30);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        table.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));

        tableCard.add(new JScrollPane(table), "grow");
        wrapper.add(tableCard, "grow");

        // Otomatis muat data dari API saat panel dibuka
        loadKasFromApi();
        return wrapper;
    }

    private void loadKasFromApi() {
        String baseUrl = ApiClient.getInstance().getBaseUrl();
        lblApiStatus.setText("Memuat dari " + baseUrl + "...");
        ApiWorker.run(() -> JsonHelper.asArray(ApiClient.getInstance().get("/kas")),
                arr -> {
                    kasTableModel.setRowCount(0);
                    for (JsonElement el : arr) {
                        JsonObject o = el.getAsJsonObject();
                        kasTableModel.addRow(new Object[]{
                            JsonHelper.intVal(o, "id"),
                            JsonHelper.str(o, "no_transaksi"),
                            JsonHelper.str(o, "tanggal"),
                            JsonHelper.str(o, "waktu"),
                            o.has("nama_kategori") && !o.get("nama_kategori").isJsonNull()
                                ? JsonHelper.str(o, "nama_kategori") : JsonHelper.str(o, "id_kategori_kas"),
                            o.has("metode_pembayaran") && !o.get("metode_pembayaran").isJsonNull()
                                ? JsonHelper.str(o, "metode_pembayaran") : JsonHelper.str(o, "id_metode_pembayaran"),
                            JsonHelper.str(o, "keterangan"),
                            JsonHelper.str(o, "kas_masuk", "0.00"),
                            JsonHelper.str(o, "kas_keluar", "0.00"),
                            JsonHelper.str(o, "biaya_admin", "0.00"),
                            JsonHelper.str(o, "nominal_bersih", "0.00")
                        });
                    }
                    lblApiStatus.setText("● Terhubung API (" + arr.size() + " baris dimuat)");
                    lblApiStatus.setForeground(new Color(0x05, 0x96, 0x69));
                },
                ex -> {
                    System.err.println("[KasModulePanel] Gagal memuat /api/kas: " + ex.getMessage());
                    ex.printStackTrace();
                    lblApiStatus.setText("● Mode Offline / Sampel (" + ex.getMessage() + ")");
                    lblApiStatus.setForeground(new Color(0xD9, 0x77, 0x06));
                });
    }

    private JPanel buildCrudMockupPanel(String titleText, String[] labels, String[] placeholders, String[] cols, Object[][] rows) {
        JPanel wrapper = new JPanel(new MigLayout("fill, insets 16, gapy 14", "[grow]", "[][][grow]"));
        wrapper.setBackground(CONTENT_BG);

        JPanel header = new JPanel(new MigLayout("fillx, insets 14 18 14 18", "[grow]", "[]"));
        header.setBackground(CARD_BG);
        header.putClientProperty(FlatClientProperties.STYLE, "arc: 12");
        JLabel title = new JLabel(titleText);
        title.setFont(new Font("Segoe UI", Font.BOLD, 15));
        title.setForeground(TEXT_DARK);
        header.add(title);
        wrapper.add(header, "growx, wrap");

        JPanel form = new JPanel(new MigLayout("fillx, insets 14 18 14 18, gapx 10", "[][grow][][grow][]", "[]"));
        form.setBackground(CARD_BG);
        form.putClientProperty(FlatClientProperties.STYLE, "arc: 12");
        for (int i = 0; i < labels.length; i++) {
            form.add(new JLabel(labels[i]));
            form.add(new JTextField(placeholders[i]), "growx");
        }
        JButton btnAdd = new JButton("Tambah / Simpan");
        btnAdd.setBackground(ACCENT_BLUE);
        btnAdd.setForeground(Color.WHITE);
        JButton btnDel = new JButton("Hapus");
        form.add(btnAdd);
        form.add(btnDel);
        wrapper.add(form, "growx, wrap");

        JPanel tableCard = new JPanel(new MigLayout("fill, insets 14", "[grow]", "[grow]"));
        tableCard.setBackground(CARD_BG);
        tableCard.putClientProperty(FlatClientProperties.STYLE, "arc: 12");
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
}