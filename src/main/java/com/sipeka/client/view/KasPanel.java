package com.sipeka.client.view;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.sipeka.client.api.ApiClient;
import com.sipeka.client.api.ApiException;
import com.sipeka.client.api.JsonHelper;
import com.sipeka.client.util.ErrorHandler;
import com.sipeka.client.util.Session;
import com.sipeka.client.worker.ApiWorker;
import net.miginfocom.swing.MigLayout;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static com.sipeka.client.view.UiKit.*;

/**
 * Modul 5 — Transaksi &amp; Kas (PIC: Azka).
 * <p>
 * Berisi 4 sub-modul dalam tab:
 * <ol>
 *   <li>Metode Pembayaran — master metode + beban admin (%) (/api/metode-pembayaran)</li>
 *   <li>Kategori Kas — master kategori pemasukan / pengeluaran (/api/kategori-kas)</li>
 *   <li>Validasi Pembayaran — validasi bukti bayar registrasi tim (/api/validasi-pembayaran)</li>
 *   <li>Kas Transaksi — buku kas panitia (/api/kas)</li>
 * </ol>
 * Terhubung ke REST API PHP melalui ApiWorker (SwingWorker) dengan fallback data sampel saat offline.
 */
public class KasPanel extends JPanel {

    // ===== Nama metode & kategori (dipakai juga oleh ReportPanel) =====
    static final String M_TUNAI    = "Tunai";
    static final String M_QRIS     = "QRIS";
    static final String M_TRANSFER = "Transfer Bank";
    static final String M_EWALLET  = "E-Wallet (Dana/OVO)";

    static final String K_SALDO       = "Kas Awal Organisasi";
    static final String K_REGISTRASI  = "Biaya Registrasi Tim";
    static final String K_SPONSOR     = "Dana Sponsor";
    static final String K_HADIAH      = "Prize Pool (Hadiah)";
    static final String K_OPERASIONAL = "Operasional & Konsumsi";

    private static final long CONTOH_NOMINAL = 150_000;

    /** {id, nama metode, beban admin %, status} */
    private static final Object[][] SAMPLE_METODE = {
        {1, M_TUNAI,              0.00, "AKTIF"},
        {2, M_QRIS,               0.70, "AKTIF"},
        {3, M_TRANSFER,           0.00, "AKTIF"},
        {4, M_EWALLET,            0.70, "AKTIF"},
        {5, "Kartu Kredit (EDC)", 2.00, "NONAKTIF"}
    };

    /** {id, nama kategori, jenis, keterangan} */
    private static final Object[][] SAMPLE_KATEGORI = {
        {1, K_REGISTRASI,  "MASUK",  "Pemasukan pendaftaran peserta turnamen"},
        {2, K_SPONSOR,     "MASUK",  "Dukungan dana dari sponsor/mitra acara"},
        {3, K_SALDO,       "MASUK",  "Alokasi kas awal dari UKM Esports"},
        {4, K_HADIAH,      "KELUAR", "Distribusi hadiah Juara 1, 2, 3 & MVP"},
        {5, "Sewa Venue & Internet", "KELUAR", "Biaya aula, listrik, dan koneksi Wi-Fi"},
        {6, K_OPERASIONAL, "KELUAR", "Konsumsi panitia, ID card, dan banner"}
    };

    /** {id, no pembayaran, nama tim, cabang, metode, tanggal bayar, nominal, status, validator} */
    private static final Object[][] SAMPLE_VALIDASI = {
        {1, "PAY-20261105-001", "Polindra Phoenix",   "MLBB", M_QRIS,     "2026-11-05", 150_000L, "TERVALIDASI", "Muhammad Azka Syamil J."},
        {2, "PAY-20261105-002", "Indramayu Garuda",   "MLBB", M_TRANSFER, "2026-11-05", 150_000L, "TERVALIDASI", "Muhammad Azka Syamil J."},
        {3, "PAY-20261106-003", "Cyber Pantura",      "MLBB", M_TUNAI,    "2026-11-06", 150_000L, "TERVALIDASI", "Muhammad Azka Syamil J."},
        {4, "PAY-20261106-004", "Cimanuk Esports",    "MLBB", M_QRIS,     "2026-11-06", 150_000L, "TERVALIDASI", "Muhammad Azka Syamil J."},
        {5, "PAY-20261107-005", "Cantigi Knight",     "MLBB", M_EWALLET,  "2026-11-07", 150_000L, "TERVALIDASI", "Muhammad Azka Syamil J."},
        {6, "PAY-20261108-006", "Bima Sakti Squad",   "MLBB", M_TRANSFER, "2026-11-08", 150_000L, "TERVALIDASI", "Muhammad Azka Syamil J."},
        {7, "PAY-20261109-007", "Wiralodra Vanguard", "MLBB", M_QRIS,     "2026-11-09", 150_000L, "PENDING",     "-"},
        {8, "PAY-20261110-008", "Polindra Valorant",  "VAL",  M_TRANSFER, "2026-11-10", 200_000L, "TERVALIDASI", "Muhammad Azka Syamil J."}
    };

    static final String[] KAS_COLS = {"ID", "No. Transaksi", "Tanggal & Waktu", "Kategori", "Metode",
        "Keterangan", "Kas Masuk", "Kas Keluar", "Biaya Admin", "Nominal Bersih"};
    static final Class<?>[] KAS_TYPES = {Integer.class, String.class, String.class, String.class, String.class,
        String.class, Long.class, Long.class, Long.class, Long.class};

    /** Data sampel buku kas (dipakai juga oleh Laporan Arus Kas di ReportPanel). */
    static List<Object[]> sampleTransaksi() {
        List<Object[]> l = new ArrayList<>();
        l.add(trx(1,  "KAS-IN-20261101-001",  "2026-11-01 09:00:00", K_SALDO,       M_TRANSFER, "Saldo Awal Kas Panitia UKM Esports",       1_500_000, 0));
        l.add(trx(2,  "KAS-IN-20261105-002",  "2026-11-05 10:15:20", K_REGISTRASI,  M_QRIS,     "Registrasi Tim Polindra Phoenix (MLBB)",     150_000, 0));
        l.add(trx(3,  "KAS-IN-20261105-003",  "2026-11-05 11:30:10", K_REGISTRASI,  M_TRANSFER, "Registrasi Tim Indramayu Garuda (MLBB)",     150_000, 0));
        l.add(trx(4,  "KAS-IN-20261106-004",  "2026-11-06 13:05:44", K_REGISTRASI,  M_TUNAI,    "Registrasi Tim Cyber Pantura (MLBB)",        150_000, 0));
        l.add(trx(5,  "KAS-IN-20261106-005",  "2026-11-06 14:20:00", K_REGISTRASI,  M_QRIS,     "Registrasi Tim Cimanuk Esports (MLBB)",      150_000, 0));
        l.add(trx(6,  "KAS-IN-20261107-006",  "2026-11-07 09:45:12", K_REGISTRASI,  M_EWALLET,  "Registrasi Tim Cantigi Knight (MLBB)",       150_000, 0));
        l.add(trx(7,  "KAS-IN-20261108-007",  "2026-11-08 16:10:05", K_REGISTRASI,  M_TRANSFER, "Registrasi Tim Bima Sakti Squad (MLBB)",     150_000, 0));
        l.add(trx(8,  "KAS-IN-20261110-008",  "2026-11-10 10:00:00", K_SPONSOR,     M_TRANSFER, "Dana Sponsor Utama (Kopi Indramayu)",      2_000_000, 0));
        l.add(trx(9,  "KAS-IN-20261110-009",  "2026-11-10 14:12:30", K_REGISTRASI,  M_TRANSFER, "Registrasi Tim Polindra Valorant (VAL)",     200_000, 0));
        l.add(trx(10, "KAS-OUT-20261112-010", "2026-11-12 15:00:00", "Sewa Venue & Internet", M_TRANSFER, "DP Sewa Aula & Paket Internet Dedicated", 0, 850_000));
        l.add(trx(11, "KAS-OUT-20261114-011", "2026-11-14 08:30:00", K_OPERASIONAL, M_TUNAI,    "Cetak Banner, ID Card & Konsumsi Week 1",          0, 425_000));
        l.add(trx(12, "KAS-OUT-20261206-012", "2026-12-06 12:00:00", K_HADIAH,      M_TRANSFER, "Alokasi Dana Prize Pool MLBB S1",                  0, 1_500_000));
        return l;
    }

    private static Object[] trx(int id, String no, String waktu, String kategori, String metode, String ket,
                                long masuk, long keluar) {
        return trx(id, no, waktu, kategori, metode, ket, masuk, keluar, samplePersen(metode));
    }

    /** Biaya admin = kas masuk × beban admin metode; nominal bersih = masuk − admin − keluar. */
    static Object[] trx(int id, String no, String waktu, String kategori, String metode, String ket,
                        long masuk, long keluar, double persenAdmin) {
        long admin = masuk > 0 ? Math.round(masuk * persenAdmin / 100.0) : 0;
        return new Object[]{id, no, waktu, kategori, metode, ket, masuk, keluar, admin, masuk - admin - keluar};
    }

    private static double samplePersen(String metode) {
        for (Object[] m : SAMPLE_METODE) if (m[1].equals(metode)) return (Double) m[2];
        return 0;
    }

    // ===== State panel =====
    private final DefaultTableModel metodeModel = model(
        new String[]{"ID", "Nama Metode", "Beban Admin (%)", "Simulasi Biaya per Rp 150.000", "Status"},
        new Class<?>[]{Integer.class, String.class, Double.class, Long.class, String.class});
    private final DefaultTableModel kategoriModel = model(
        new String[]{"ID", "Nama Kategori", "Jenis", "Keterangan", "Jumlah Transaksi"},
        new Class<?>[]{Integer.class, String.class, String.class, String.class, Integer.class});
    private final DefaultTableModel validasiModel = model(
        new String[]{"ID", "No. Pembayaran", "Nama Tim", "Cabang", "Metode", "Tanggal Bayar", "Nominal", "Status", "Validator"},
        new Class<?>[]{Integer.class, String.class, String.class, String.class, String.class, String.class, Long.class, String.class, String.class});
    private final DefaultTableModel kasModel = model(KAS_COLS, KAS_TYPES);

    private final Map<String, Integer> metodeIdMap = new LinkedHashMap<>();
    private final Map<String, Integer> kategoriIdMap = new LinkedHashMap<>();
    private boolean sampleMode;

    private final JLabel lblValTotal = statValue(), lblValOk = statValue(), lblValWait = statValue(), lblValReject = statValue();
    private final JLabel lblKasMasuk = statValue(), lblKasKeluar = statValue(), lblKasSaldo = statValue();

    public KasPanel() {
        setLayout(new MigLayout("fill, insets 20", "[grow]", "[grow]"));
        setBackground(CONTENT_BG);

        JTabbedPane tabs = UiKit.tabs();
        tabs.addTab("Metode Pembayaran", createMetodeTab());
        tabs.addTab("Kategori Kas", createKategoriTab());
        tabs.addTab("Validasi Pembayaran", createValidasiTab());
        tabs.addTab("Kas Transaksi", createKasTransaksiTab());
        add(tabs, "grow");

        if (Session.isOfflineMode()) {
            loadSampleSnapshot();
            refreshAfterKasChange();
            refreshValidasiStats();
        } else {
            reload();
        }
    }

    public void reload() {
        ApiWorker.run(this::fetchAllFromApi,
                this::applyApiSnapshot,
                error -> {
                    System.err.println("[KasPanel] Gagal memuat data kas dari API: " + error.getMessage());
                    error.printStackTrace();
                    if (ErrorHandler.canUseSampleData(error)) {
                        sampleMode = true;
                        loadSampleSnapshot();
                        refreshAfterKasChange();
                        refreshValidasiStats();
                    } else {
                        warn(ErrorHandler.describe(error));
                    }
                });
    }

    private void loadSampleSnapshot() {
        metodeModel.setRowCount(0);
        metodeIdMap.clear();
        for (Object[] m : SAMPLE_METODE) {
            metodeIdMap.put((String) m[1], (Integer) m[0]);
            metodeModel.addRow(metodeRow((Integer) m[0], (String) m[1], (Double) m[2], (String) m[3]));
        }

        kategoriModel.setRowCount(0);
        kategoriIdMap.clear();
        for (Object[] k : SAMPLE_KATEGORI) {
            kategoriIdMap.put((String) k[1], (Integer) k[0]);
            kategoriModel.addRow(new Object[]{k[0], k[1], k[2], k[3], 0});
        }

        validasiModel.setRowCount(0);
        for (Object[] v : SAMPLE_VALIDASI) validasiModel.addRow(v.clone());

        kasModel.setRowCount(0);
        for (Object[] t : sampleTransaksi()) kasModel.addRow(t);
    }

    private KasSnapshot fetchAllFromApi() throws IOException, ApiException {
        ApiClient api = ApiClient.getInstance();
        JsonArray metodeArr = JsonHelper.asArray(api.get("/metode-pembayaran"));
        JsonArray kategoriArr = JsonHelper.asArray(api.get("/kategori-kas"));
        JsonArray validasiArr = JsonHelper.asArray(api.get("/validasi-pembayaran"));
        JsonArray kasArr = JsonHelper.asArray(api.get("/kas"));
        return new KasSnapshot(metodeArr, kategoriArr, validasiArr, kasArr);
    }

    private void applyApiSnapshot(KasSnapshot snap) {
        sampleMode = false;

        metodeModel.setRowCount(0);
        metodeIdMap.clear();
        for (JsonElement el : snap.metodeArr) {
            JsonObject o = el.getAsJsonObject();
            int id = JsonHelper.intVal(o, "id");
            String ket = JsonHelper.str(o, "keterangan");
            double beban = JsonHelper.doubleVal(o, "beban_persen");
            String status = JsonHelper.boolVal(o, "active", true) ? "AKTIF" : "NONAKTIF";
            metodeIdMap.put(ket, id);
            metodeModel.addRow(metodeRow(id, ket, beban, status));
        }

        kategoriModel.setRowCount(0);
        kategoriIdMap.clear();
        for (JsonElement el : snap.kategoriArr) {
            JsonObject o = el.getAsJsonObject();
            int id = JsonHelper.intVal(o, "id");
            String nama = JsonHelper.str(o, "nama_kategori");
            String jenis = JsonHelper.str(o, "jenis");
            String ket = JsonHelper.str(o, "keterangan");
            kategoriIdMap.put(nama, id);
            kategoriModel.addRow(new Object[]{id, nama, jenis, ket, 0});
        }

        validasiModel.setRowCount(0);
        for (JsonElement el : snap.validasiArr) {
            JsonObject o = el.getAsJsonObject();
            validasiModel.addRow(new Object[]{
                    JsonHelper.intVal(o, "id"),
                    JsonHelper.str(o, "no_pembayaran"),
                    JsonHelper.str(o, "nama_tim"),
                    JsonHelper.str(o, "cabang_game"),
                    JsonHelper.str(o, "metode_bayar"),
                    JsonHelper.str(o, "tanggal_bayar"),
                    Math.round(JsonHelper.doubleVal(o, "nominal")),
                    JsonHelper.str(o, "status_validasi"),
                    JsonHelper.str(o, "validator")
            });
        }

        kasModel.setRowCount(0);
        for (JsonElement el : snap.kasArr) {
            JsonObject o = el.getAsJsonObject();
            kasModel.addRow(new Object[]{
                    JsonHelper.intVal(o, "id"),
                    JsonHelper.str(o, "no_transaksi"),
                    JsonHelper.str(o, "tanggal") + " " + JsonHelper.str(o, "waktu"),
                    JsonHelper.str(o, "nama_kategori"),
                    JsonHelper.str(o, "metode_pembayaran"),
                    JsonHelper.str(o, "keterangan"),
                    Math.round(JsonHelper.doubleVal(o, "kas_masuk")),
                    Math.round(JsonHelper.doubleVal(o, "kas_keluar")),
                    Math.round(JsonHelper.doubleVal(o, "biaya_admin")),
                    Math.round(JsonHelper.doubleVal(o, "nominal_bersih"))
            });
        }

        refreshAfterKasChange();
        refreshValidasiStats();
    }

    // =====================================================================
    // TAB 1 — METODE PEMBAYARAN
    // =====================================================================
    private JPanel createMetodeTab() {
        JPanel wrap = tabWrapper("[][grow]");

        JTextField txtNama = field("", "Contoh: Virtual Account BNI");
        JSpinner spPersen = new JSpinner(new SpinnerNumberModel(0.0, 0.0, 10.0, 0.05));
        spPersen.setEditor(new JSpinner.NumberEditor(spPersen, "0.00"));
        JComboBox<String> cbStatus = new JComboBox<>(new String[]{"AKTIF", "NONAKTIF"});
        JButton btnTambah = button("Tambah", BLUE);
        JButton btnHapus = button("Hapus", null);

        JPanel form = card("fillx, insets 14 18 14 18, gapx 10", "[][grow][][90!][][110!]16[][]", "[]");
        form.add(new JLabel("Nama Metode:"));
        form.add(txtNama, "growx");
        form.add(new JLabel("Beban Admin (%):"));
        form.add(spPersen, "growx");
        form.add(new JLabel("Status:"));
        form.add(cbStatus, "growx");
        form.add(btnTambah);
        form.add(btnHapus);

        JTable table = table(metodeModel);
        render(table, centerRenderer(), 0);
        render(table, textRenderer(v -> persen(((Number) v).doubleValue()), SwingConstants.CENTER, null), 2);
        render(table, rupiahRenderer(false), 3);
        render(table, badgeRenderer(), 4);
        widths(table, 50, 260, 130, 220, 110);

        btnTambah.addActionListener(e -> {
            String nama = txtNama.getText().trim();
            if (nama.isEmpty()) { warn("Nama metode pembayaran wajib diisi."); return; }
            double persen = ((Number) spPersen.getValue()).doubleValue();
            String status = (String) cbStatus.getSelectedItem();

            JsonObject body = new JsonObject();
            body.addProperty("keterangan", nama);
            body.addProperty("beban_persen", persen);
            body.addProperty("active", "AKTIF".equals(status) ? 1 : 0);

            ApiWorker.run(() -> {
                        ApiClient.getInstance().post("/metode-pembayaran", body);
                        return null;
                    },
                    ignored -> {
                        txtNama.setText("");
                        spPersen.setValue(0.0);
                        reload();
                    },
                    error -> {
                        System.err.println("[KasPanel] Gagal tambah metode pembayaran: " + error.getMessage());
                        error.printStackTrace();
                        if (canFallbackLocal(error)) {
                            int id = nextId(metodeModel);
                            metodeIdMap.put(nama, id);
                            metodeModel.addRow(metodeRow(id, nama, persen, status));
                            txtNama.setText("");
                            spPersen.setValue(0.0);
                        } else {
                            warn(ErrorHandler.describe(error));
                        }
                    });
        });

        btnHapus.addActionListener(e -> {
            int v = table.getSelectedRow();
            if (v < 0) { warn("Pilih data metode pembayaran yang akan dihapus terlebih dahulu."); return; }
            int r = table.convertRowIndexToModel(v);
            String nama = (String) metodeModel.getValueAt(r, 1);
            if (countUsage(4, nama) > 0) {
                warn("Metode ini sudah dipakai pada transaksi kas sehingga tidak dapat dihapus.\nUbah status menjadi NONAKTIF.");
                return;
            }
            int id = (Integer) metodeModel.getValueAt(r, 0);
            int ok = JOptionPane.showConfirmDialog(this, "Hapus data metode pembayaran \"" + nama + "\"?",
                    "Konfirmasi Hapus", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (ok != JOptionPane.YES_OPTION) return;

            ApiWorker.run(() -> {
                        ApiClient.getInstance().delete("/metode-pembayaran/" + id);
                        return null;
                    },
                    ignored -> reload(),
                    error -> {
                        System.err.println("[KasPanel] Gagal hapus metode pembayaran: " + error.getMessage());
                        error.printStackTrace();
                        if (canFallbackLocal(error)) {
                            metodeModel.removeRow(r);
                        } else {
                            warn(ErrorHandler.describe(error));
                        }
                    });
        });

        wrap.add(form, "growx, wrap");
        wrap.add(tableCard("Daftar Metode Pembayaran",
            "Beban admin (%) otomatis dipotong dari setiap kas masuk sesuai metode yang dipilih", table), "grow");
        return wrap;
    }

    private static Object[] metodeRow(int id, String nama, double persen, String status) {
        return new Object[]{id, nama, persen, Math.round(CONTOH_NOMINAL * persen / 100.0), status};
    }

    // =====================================================================
    // TAB 2 — KATEGORI KAS
    // =====================================================================
    private JPanel createKategoriTab() {
        JPanel wrap = tabWrapper("[][grow]");

        JTextField txtNama = field("", "Contoh: Merchandise");
        JComboBox<String> cbJenis = new JComboBox<>(new String[]{"MASUK", "KELUAR"});
        JTextField txtKet = field("", "Keterangan singkat kategori");
        JButton btnTambah = button("Tambah", BLUE);
        JButton btnHapus = button("Hapus", null);

        JPanel form = card("fillx, insets 14 18 14 18, gapx 10", "[][grow][][100!][][grow]16[][]", "[]");
        form.add(new JLabel("Nama Kategori:"));
        form.add(txtNama, "growx");
        form.add(new JLabel("Jenis:"));
        form.add(cbJenis, "growx");
        form.add(new JLabel("Keterangan:"));
        form.add(txtKet, "growx");
        form.add(btnTambah);
        form.add(btnHapus);

        JTable table = table(kategoriModel);
        render(table, centerRenderer(), 0, 4);
        render(table, badgeRenderer(), 2);
        widths(table, 50, 210, 100, 340, 130);

        btnTambah.addActionListener(e -> {
            String nama = txtNama.getText().trim();
            if (nama.isEmpty()) { warn("Nama kategori wajib diisi."); return; }
            String jenis = (String) cbJenis.getSelectedItem();
            String ket = txtKet.getText().trim().isEmpty() ? "-" : txtKet.getText().trim();

            JsonObject body = new JsonObject();
            body.addProperty("nama_kategori", nama);
            body.addProperty("jenis", jenis);
            body.addProperty("keterangan", ket);

            ApiWorker.run(() -> {
                        ApiClient.getInstance().post("/kategori-kas", body);
                        return null;
                    },
                    ignored -> {
                        txtNama.setText("");
                        txtKet.setText("");
                        reload();
                    },
                    error -> {
                        System.err.println("[KasPanel] Gagal tambah kategori kas: " + error.getMessage());
                        error.printStackTrace();
                        if (canFallbackLocal(error)) {
                            int id = nextId(kategoriModel);
                            kategoriIdMap.put(nama, id);
                            kategoriModel.addRow(new Object[]{id, nama, jenis, ket, 0});
                            txtNama.setText("");
                            txtKet.setText("");
                        } else {
                            warn(ErrorHandler.describe(error));
                        }
                    });
        });

        btnHapus.addActionListener(e -> {
            int v = table.getSelectedRow();
            if (v < 0) { warn("Pilih data kategori kas yang akan dihapus terlebih dahulu."); return; }
            int r = table.convertRowIndexToModel(v);
            if ((Integer) kategoriModel.getValueAt(r, 4) > 0) {
                warn("Kategori ini masih memiliki transaksi kas sehingga tidak dapat dihapus.");
                return;
            }
            int id = (Integer) kategoriModel.getValueAt(r, 0);
            String nama = (String) kategoriModel.getValueAt(r, 1);
            int ok = JOptionPane.showConfirmDialog(this, "Hapus data kategori kas \"" + nama + "\"?",
                    "Konfirmasi Hapus", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (ok != JOptionPane.YES_OPTION) return;

            ApiWorker.run(() -> {
                        ApiClient.getInstance().delete("/kategori-kas/" + id);
                        return null;
                    },
                    ignored -> reload(),
                    error -> {
                        System.err.println("[KasPanel] Gagal hapus kategori kas: " + error.getMessage());
                        error.printStackTrace();
                        if (canFallbackLocal(error)) {
                            kategoriModel.removeRow(r);
                        } else {
                            warn(ErrorHandler.describe(error));
                        }
                    });
        });

        wrap.add(form, "growx, wrap");
        wrap.add(tableCard("Daftar Kategori Kas",
            "Jenis MASUK menambah saldo, jenis KELUAR mengurangi saldo kas panitia", table), "grow");
        return wrap;
    }

    // =====================================================================
    // TAB 3 — VALIDASI PEMBAYARAN
    // =====================================================================
    private JPanel createValidasiTab() {
        JPanel wrap = tabWrapper("[][][grow]");

        JPanel stats = transparent("fillx, insets 0, gapx 14", "[grow,fill][grow,fill][grow,fill][grow,fill]", "[]");
        stats.add(statCard("Total Pengajuan", lblValTotal, "Bukti pembayaran registrasi", BLUE));
        stats.add(statCard("Tervalidasi", lblValOk, "Status tim otomatis LUNAS", GREEN));
        stats.add(statCard("Menunggu Validasi", lblValWait, "Perlu dicek bendahara", AMBER));
        stats.add(statCard("Ditolak", lblValReject, "Bukti bayar tidak valid", RED));

        JTable table = table(validasiModel);
        render(table, centerRenderer(), 0, 3, 5);
        render(table, rupiahRenderer(false), 6);
        render(table, badgeRenderer(), 7);
        widths(table, 45, 150, 160, 80, 150, 110, 110, 125, 100);

        JButton btnValidasi = button("Validasi Pembayaran", GREEN);
        JButton btnTolak = button("Tolak", RED);
        btnValidasi.addActionListener(e -> prosesValidasi(table, true));
        btnTolak.addActionListener(e -> prosesValidasi(table, false));

        JPanel action = card("fillx, insets 12 18 12 18, gapx 10", "[grow][][]", "[]");
        action.add(label("Pilih baris PENDING/MENUNGGU lalu klik Validasi: tim otomatis LUNAS & kas masuk tercatat.",
            Font.PLAIN, 12, TEXT_MUTED), "growx, wmin 0");
        action.add(btnValidasi);
        action.add(btnTolak);

        wrap.add(stats, "growx, wrap");
        wrap.add(action, "growx, wrap");
        wrap.add(tableCard("Daftar Validasi Pembayaran",
            "Biaya registrasi: MLBB Rp 150.000 • Valorant Rp 200.000 per tim", table), "grow");
        return wrap;
    }

    private void prosesValidasi(JTable table, boolean setujui) {
        int v = table.getSelectedRow();
        if (v < 0) { warn("Pilih data pembayaran terlebih dahulu."); return; }
        int r = table.convertRowIndexToModel(v);
        String currentStatus = String.valueOf(validasiModel.getValueAt(r, 7));
        if (!"PENDING".equalsIgnoreCase(currentStatus) && !"MENUNGGU".equalsIgnoreCase(currentStatus)) {
            warn("Hanya pembayaran berstatus PENDING/MENUNGGU yang dapat diproses.");
            return;
        }
        int idValidasi = (Integer) validasiModel.getValueAt(r, 0);
        String noBayar = (String) validasiModel.getValueAt(r, 1);
        String tim = (String) validasiModel.getValueAt(r, 2);
        String validator = Session.getNama() != null ? Session.getNama() : "Bendahara";
        int validatorId = Session.getUserId() > 0 ? Session.getUserId() : 2;
        String newStatus = setujui ? "TERVALIDASI" : "DITOLAK";

        if (!setujui) {
            int ok = JOptionPane.showConfirmDialog(this, "Tolak pembayaran " + noBayar + " (" + tim + ")?",
                "Konfirmasi Penolakan", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (ok != JOptionPane.YES_OPTION) return;
        }

        JsonObject body = new JsonObject();
        body.addProperty("status_validasi", newStatus);
        body.addProperty("id_user_validator", validatorId);

        ApiWorker.run(() -> {
                    ApiClient.getInstance().put("/validasi-pembayaran/" + idValidasi, body);
                    return null;
                },
                ignored -> {
                    reload();
                    JOptionPane.showMessageDialog(this,
                            setujui ? "Pembayaran " + noBayar + " tervalidasi.\n• Status tim " + tim + " → LUNAS\n• Kas masuk tercatat di database."
                                    : "Pembayaran " + noBayar + " ditolak.",
                            "Validasi Pembayaran", JOptionPane.INFORMATION_MESSAGE);
                },
                error -> {
                    System.err.println("[KasPanel] Gagal proses validasi pembayaran: " + error.getMessage());
                    error.printStackTrace();
                    if (canFallbackLocal(error)) {
                        validasiModel.setValueAt(newStatus, r, 7);
                        validasiModel.setValueAt(validator, r, 8);
                        if (setujui) {
                            String metode = (String) validasiModel.getValueAt(r, 4);
                            long nominal = (Long) validasiModel.getValueAt(r, 6);
                            String tanggal = LocalDate.now().toString();
                            String noKas = generateNoTransaksi(true, tanggal);
                            kasModel.addRow(trx(nextId(kasModel), noKas, tanggal + " " + jamSekarang(), K_REGISTRASI, metode,
                                "Registrasi tim " + tim + " (" + validasiModel.getValueAt(r, 3) + ")", nominal, 0, persenAdmin(metode)));
                            refreshAfterKasChange();
                        }
                        refreshValidasiStats();
                    } else {
                        warn(ErrorHandler.describe(error));
                    }
                });
    }

    private void refreshValidasiStats() {
        int ok = 0, wait = 0, reject = 0;
        for (int r = 0; r < validasiModel.getRowCount(); r++) {
            String s = String.valueOf(validasiModel.getValueAt(r, 7)).toUpperCase();
            switch (s) {
                case "TERVALIDASI" -> ok++;
                case "PENDING", "MENUNGGU" -> wait++;
                case "DITOLAK" -> reject++;
                default -> { }
            }
        }
        lblValTotal.setText(validasiModel.getRowCount() + " Pengajuan");
        lblValOk.setText(ok + " Tim");
        lblValWait.setText(wait + " Tim");
        lblValReject.setText(reject + " Tim");
    }

    // =====================================================================
    // TAB 4 — KAS TRANSAKSI
    // =====================================================================
    private JPanel createKasTransaksiTab() {
        JPanel wrap = tabWrapper("[][][grow]");

        JPanel stats = transparent("fillx, insets 0, gapx 14", "[grow,fill][grow,fill][grow,fill]", "[]");
        stats.add(statCard("Total Kas Masuk", lblKasMasuk, "Registrasi, sponsorship & saldo awal", GREEN));
        stats.add(statCard("Total Kas Keluar + Biaya Admin", lblKasKeluar, "Operasional, hadiah & potongan admin", RED));
        stats.add(statCard("Saldo Kas Bersih", lblKasSaldo, "Khusus panitia (akses kas)", BLUE));

        JTextField txtTanggal = field(LocalDate.now().toString(), "yyyy-MM-dd");
        JComboBox<String> cbKategori = new JComboBox<>();
        JComboBox<String> cbMetode = new JComboBox<>();
        JTextField txtKet = field("", "Contoh: Registrasi tim Delta Squad (MLBB)");
        JTextField txtNominal = field("", "150000");
        JButton btnSimpan = button("Simpan Transaksi", GREEN);
        JButton btnHapus = button("Hapus", null);

        Runnable isiKategori = () -> fillCombo(cbKategori, kategoriModel, false);
        Runnable isiMetode = () -> fillCombo(cbMetode, metodeModel, true);
        isiKategori.run();
        isiMetode.run();
        kategoriModel.addTableModelListener(e -> isiKategori.run());
        metodeModel.addTableModelListener(e -> isiMetode.run());

        JPanel form = card("fillx, insets 14 18 14 18, gapx 10, gapy 10", "[][grow][][grow][][grow]", "[][]");
        form.add(new JLabel("Tanggal:"));
        form.add(txtTanggal, "growx");
        form.add(new JLabel("Kategori:"));
        form.add(cbKategori, "growx");
        form.add(new JLabel("Metode:"));
        form.add(cbMetode, "growx, wrap");
        form.add(new JLabel("Keterangan:"));
        form.add(txtKet, "span 3, growx");
        form.add(new JLabel("Nominal (Rp):"));
        form.add(txtNominal, "growx, split 3");
        form.add(btnSimpan);
        form.add(btnHapus);

        JTable table = table(kasModel);
        render(table, centerRenderer(), 0, 2);
        render(table, rupiahRenderer(false), 6, 7, 8);
        render(table, rupiahRenderer(true), 9);
        widths(table, 40, 170, 135, 160, 150, 290, 110, 105, 100, 120);

        btnSimpan.addActionListener(e -> {
            String tanggal = txtTanggal.getText().trim();
            String kategori = (String) cbKategori.getSelectedItem();
            String metode = (String) cbMetode.getSelectedItem();
            String ket = txtKet.getText().trim();
            long nominal = parseRupiah(txtNominal.getText());
            if (!tanggal.matches("\\d{4}-\\d{2}-\\d{2}")) { warn("Format tanggal harus yyyy-MM-dd."); return; }
            if (kategori == null || metode == null) { warn("Kategori dan metode wajib dipilih."); return; }
            if (ket.isEmpty()) { warn("Keterangan transaksi wajib diisi."); return; }
            if (nominal <= 0) { warn("Nominal harus lebih dari 0."); return; }

            boolean masuk = "MASUK".equals(jenisKategori(kategori));
            String no = generateNoTransaksi(masuk, tanggal);
            String waktu = jamSekarang() + ":00";

            JsonObject body = new JsonObject();
            body.addProperty("no_transaksi", no);
            body.addProperty("tanggal", tanggal);
            body.addProperty("waktu", waktu);
            body.addProperty("id_kategori_kas", kategoriIdMap.getOrDefault(kategori, 1));
            body.addProperty("id_metode_pembayaran", metodeIdMap.getOrDefault(metode, 1));
            body.addProperty("id_user", Session.getUserId() > 0 ? Session.getUserId() : 2);
            body.addProperty("keterangan", ket);
            body.addProperty("kas_masuk", masuk ? nominal : 0);
            body.addProperty("kas_keluar", masuk ? 0 : nominal);

            ApiWorker.run(() -> {
                        ApiClient.getInstance().post("/kas", body);
                        return null;
                    },
                    ignored -> {
                        txtKet.setText("");
                        txtNominal.setText("");
                        reload();
                        JOptionPane.showMessageDialog(this, "Transaksi " + no + " berhasil disimpan ke database.",
                                "Kas Transaksi", JOptionPane.INFORMATION_MESSAGE);
                    },
                    error -> {
                        System.err.println("[KasPanel] Gagal simpan transaksi kas: " + error.getMessage());
                        error.printStackTrace();
                        if (canFallbackLocal(error)) {
                            kasModel.addRow(trx(nextId(kasModel), no, tanggal + " " + jamSekarang(), kategori, metode, ket,
                                    masuk ? nominal : 0, masuk ? 0 : nominal, persenAdmin(metode)));
                            refreshAfterKasChange();
                            txtKet.setText("");
                            txtNominal.setText("");
                            JOptionPane.showMessageDialog(this, "Transaksi " + no + " disimpan lokal (mode offline).",
                                    "Kas Transaksi", JOptionPane.INFORMATION_MESSAGE);
                        } else {
                            warn(ErrorHandler.describe(error));
                        }
                    });
        });

        btnHapus.addActionListener(e -> {
            int v = table.getSelectedRow();
            if (v < 0) { warn("Pilih data transaksi kas yang akan dihapus terlebih dahulu."); return; }
            int r = table.convertRowIndexToModel(v);
            int id = (Integer) kasModel.getValueAt(r, 0);
            String no = (String) kasModel.getValueAt(r, 1);
            int ok = JOptionPane.showConfirmDialog(this, "Hapus data transaksi kas \"" + no + "\"?",
                    "Konfirmasi Hapus", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (ok != JOptionPane.YES_OPTION) return;

            ApiWorker.run(() -> {
                        ApiClient.getInstance().delete("/kas/" + id);
                        return null;
                    },
                    ignored -> reload(),
                    error -> {
                        System.err.println("[KasPanel] Gagal hapus transaksi kas: " + error.getMessage());
                        error.printStackTrace();
                        if (canFallbackLocal(error)) {
                            kasModel.removeRow(r);
                            refreshAfterKasChange();
                        } else {
                            warn(ErrorHandler.describe(error));
                        }
                    });
        });

        wrap.add(stats, "growx, wrap");
        wrap.add(form, "growx, wrap");
        wrap.add(tableCard("Buku Kas Transaksi",
            "Nominal Bersih = Kas Masuk − Biaya Admin − Kas Keluar", table), "grow");
        return wrap;
    }

    private void refreshAfterKasChange() {
        long masuk = 0, keluar = 0, admin = 0, bersih = 0;
        for (int r = 0; r < kasModel.getRowCount(); r++) {
            masuk += (Long) kasModel.getValueAt(r, 6);
            keluar += (Long) kasModel.getValueAt(r, 7);
            admin += (Long) kasModel.getValueAt(r, 8);
            bersih += (Long) kasModel.getValueAt(r, 9);
        }
        lblKasMasuk.setText(rupiah(masuk));
        lblKasKeluar.setText(rupiah(keluar + admin));
        lblKasSaldo.setText(rupiah(bersih));
        lblKasSaldo.setForeground(bersih < 0 ? RED : TEXT_DARK);

        for (int r = 0; r < kategoriModel.getRowCount(); r++) {
            int count = countUsage(3, (String) kategoriModel.getValueAt(r, 1));
            if (!Integer.valueOf(count).equals(kategoriModel.getValueAt(r, 4))) kategoriModel.setValueAt(count, r, 4);
        }
    }

    private boolean canFallbackLocal(Exception error) {
        if (Session.isOfflineMode()) {
            return true;
        }
        return sampleMode ? ErrorHandler.canUseSampleData(error) : ErrorHandler.isServiceUnavailable(error);
    }

    // =====================================================================
    // Helper
    // =====================================================================
    private int countUsage(int kasColumn, String value) {
        int n = 0;
        for (int r = 0; r < kasModel.getRowCount(); r++) if (value.equals(kasModel.getValueAt(r, kasColumn))) n++;
        return n;
    }

    private double persenAdmin(String metode) {
        for (int r = 0; r < metodeModel.getRowCount(); r++) {
            if (metode.equals(metodeModel.getValueAt(r, 1))) return (Double) metodeModel.getValueAt(r, 2);
        }
        return 0;
    }

    private String jenisKategori(String kategori) {
        for (int r = 0; r < kategoriModel.getRowCount(); r++) {
            if (kategori.equals(kategoriModel.getValueAt(r, 1))) return (String) kategoriModel.getValueAt(r, 2);
        }
        return "MASUK";
    }

    /** Format: KAS-IN-yyyyMMdd-NNN / KAS-OUT-yyyyMMdd-NNN (NNN = urutan per jenis). */
    private String generateNoTransaksi(boolean masuk, String tanggal) {
        String prefix = masuk ? "KAS-IN-" : "KAS-OUT-";
        int seq = 0;
        for (int r = 0; r < kasModel.getRowCount(); r++) {
            if (((String) kasModel.getValueAt(r, 1)).startsWith(prefix)) seq++;
        }
        return prefix + tanggal.replace("-", "") + "-" + String.format("%03d", seq + 1);
    }

    private static String jamSekarang() {
        return LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
    }

    /** Isi combo dari kolom nama (kolom 1); jika aktifSaja, hanya baris berstatus AKTIF (kolom 4). */
    private static void fillCombo(JComboBox<String> combo, DefaultTableModel m, boolean aktifSaja) {
        Object selected = combo.getSelectedItem();
        combo.removeAllItems();
        for (int r = 0; r < m.getRowCount(); r++) {
            if (aktifSaja && !"AKTIF".equals(m.getValueAt(r, 4))) continue;
            combo.addItem((String) m.getValueAt(r, 1));
        }
        if (selected != null) combo.setSelectedItem(selected);
    }

    private void warn(String msg) {
        JOptionPane.showMessageDialog(this, msg, "Peringatan", JOptionPane.WARNING_MESSAGE);
    }

    private record KasSnapshot(JsonArray metodeArr, JsonArray kategoriArr, JsonArray validasiArr, JsonArray kasArr) {
    }
}
