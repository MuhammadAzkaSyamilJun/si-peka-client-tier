package com.sipeka.client.controller;

import com.google.gson.JsonObject;
import com.google.gson.reflect.TypeToken;
import com.sipeka.client.api.ApiClient;
import com.sipeka.client.api.ApiException;
import com.sipeka.client.model.KasTransaksi;
import com.sipeka.client.model.KategoriKas;
import com.sipeka.client.model.MetodePembayaran;
import com.sipeka.client.model.ValidasiPembayaran;
import com.sipeka.client.util.ErrorHandler;
import com.sipeka.client.util.Session;
import com.sipeka.client.view.KasPanel;
import com.sipeka.client.worker.ApiWorker;

import java.io.IOException;
import java.lang.reflect.Type;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Controller MVC untuk Modul 5 — Transaksi &amp; Kas ({@link KasPanel}).
 * <p>
 * Mengelola seluruh komunikasi REST API (/api/metode-pembayaran, /api/kategori-kas,
 * /api/validasi-pembayaran, /api/kas) melalui {@link ApiWorker} (SwingWorker),
 * validasi input form, event listener tombol, dan fallback data sampel saat offline.
 */
public final class KasController {
    private static final String EP_METODE = "/metode-pembayaran";
    private static final String EP_KATEGORI = "/kategori-kas";
    private static final String EP_VALIDASI = "/validasi-pembayaran";
    private static final String EP_KAS = "/kas";

    private static final Type METODE_LIST_TYPE = new TypeToken<List<MetodePembayaran>>() { }.getType();
    private static final Type KATEGORI_LIST_TYPE = new TypeToken<List<KategoriKas>>() { }.getType();
    private static final Type VALIDASI_LIST_TYPE = new TypeToken<List<ValidasiPembayaran>>() { }.getType();
    private static final Type KAS_LIST_TYPE = new TypeToken<List<KasTransaksi>>() { }.getType();

    // Nama metode & kategori sampel (dipakai juga oleh ReportController saat offline)
    public static final String M_TUNAI = "Tunai";
    public static final String M_QRIS = "QRIS";
    public static final String M_TRANSFER = "Transfer Bank";
    public static final String M_EWALLET = "E-Wallet (Dana/OVO)";

    public static final String K_SALDO = "Kas Awal Organisasi";
    public static final String K_REGISTRASI = "Biaya Registrasi Tim";
    public static final String K_SPONSOR = "Dana Sponsor";
    public static final String K_HADIAH = "Prize Pool (Hadiah)";
    public static final String K_OPERASIONAL = "Operasional & Konsumsi";

    private final KasPanel view;
    private final ApiClient api;

    private final List<MetodePembayaran> metodeList = new ArrayList<>();
    private final List<KategoriKas> kategoriList = new ArrayList<>();
    private final List<ValidasiPembayaran> validasiList = new ArrayList<>();
    private final List<KasTransaksi> kasList = new ArrayList<>();
    private boolean sampleMode;

    public KasController(KasPanel view) {
        this(view, ApiClient.getInstance());
    }

    public KasController(KasPanel view, ApiClient api) {
        this.view = Objects.requireNonNull(view, "view");
        this.api = Objects.requireNonNull(api, "api");
        setupEventHandlers();
        loadInitialData();
    }

    // ===== Siklus Hidup Controller =====

    private void setupEventHandlers() {
        view.getBtnTambahMetode().addActionListener(e -> handleTambahMetode());
        view.getBtnHapusMetode().addActionListener(e -> handleHapusMetode());
        view.getBtnTambahKategori().addActionListener(e -> handleTambahKategori());
        view.getBtnHapusKategori().addActionListener(e -> handleHapusKategori());
        view.getBtnValidasi().addActionListener(e -> handleProsesValidasi(true));
        view.getBtnTolak().addActionListener(e -> handleProsesValidasi(false));
        view.getBtnSimpanKas().addActionListener(e -> handleSimpanKas());
        view.getBtnHapusKas().addActionListener(e -> handleHapusKas());
    }

    private void loadInitialData() {
        if (Session.isOfflineMode()) {
            loadSampleSnapshot();
        } else {
            reload();
        }
    }

    public void reload() {
        ApiWorker.run(this::fetchAllFromApi,
                this::applySnapshot,
                error -> {
                    System.err.println("[KasController] Gagal memuat data kas dari API: " + error.getMessage());
                    if (ErrorHandler.canUseSampleData(error)) {
                        sampleMode = true;
                        loadSampleSnapshot();
                    } else {
                        view.showWarning(ErrorHandler.describe(error));
                    }
                });
    }

    private KasSnapshot fetchAllFromApi() throws IOException, ApiException {
        List<MetodePembayaran> metode = nonNull(api.get(EP_METODE, METODE_LIST_TYPE));
        List<KategoriKas> kategori = nonNull(api.get(EP_KATEGORI, KATEGORI_LIST_TYPE));
        List<ValidasiPembayaran> validasi = nonNull(api.get(EP_VALIDASI, VALIDASI_LIST_TYPE));
        List<KasTransaksi> kas = nonNull(api.get(EP_KAS, KAS_LIST_TYPE));
        return new KasSnapshot(metode, kategori, validasi, kas);
    }

    private void applySnapshot(KasSnapshot snap) {
        sampleMode = false;
        metodeList.clear();
        metodeList.addAll(snap.metode);
        kategoriList.clear();
        kategoriList.addAll(snap.kategori);
        validasiList.clear();
        validasiList.addAll(snap.validasi);
        kasList.clear();
        kasList.addAll(snap.kas);
        syncView();
    }

    private void loadSampleSnapshot() {
        metodeList.clear();
        metodeList.addAll(sampleMetode());
        kategoriList.clear();
        kategoriList.addAll(sampleKategori());
        validasiList.clear();
        validasiList.addAll(sampleValidasi());
        kasList.clear();
        kasList.addAll(sampleTransaksi());
        syncView();
    }

    private void syncView() {
        view.setMetodeRows(metodeList);
        view.setKasRows(kasList);
        view.setKategoriRows(kategoriList, computeKategoriUsage());
        view.setValidasiRows(validasiList);
        refreshStats();
    }

    private void refreshStats() {
        long masuk = 0, keluar = 0, admin = 0, bersih = 0;
        for (KasTransaksi t : kasList) {
            masuk += Math.round(t.getKasMasuk());
            keluar += Math.round(t.getKasKeluar());
            admin += Math.round(t.getBiayaAdmin());
            bersih += Math.round(t.getNominalBersih());
        }
        view.updateKasStats(masuk, keluar + admin, bersih);

        int ok = 0, wait = 0, reject = 0;
        for (ValidasiPembayaran v : validasiList) {
            switch (v.getStatusValidasi().toUpperCase()) {
                case "TERVALIDASI" -> ok++;
                case "PENDING", "MENUNGGU" -> wait++;
                case "DITOLAK" -> reject++;
                default -> { }
            }
        }
        view.updateValidasiStats(validasiList.size(), ok, wait, reject);
    }

    // ===== Event Handlers Tab 1: Metode Pembayaran =====

    private void handleTambahMetode() {
        String nama = safeTrim(view.getMetodeNamaInput());
        if (nama.isEmpty()) {
            view.showWarning("Nama metode pembayaran wajib diisi.");
            return;
        }
        double persen = view.getMetodePersenInput();
        boolean active = "AKTIF".equals(view.getMetodeStatusInput());

        JsonObject body = new JsonObject();
        body.addProperty("keterangan", nama);
        body.addProperty("beban_persen", persen);
        body.addProperty("active", active ? 1 : 0);

        ApiWorker.run(() -> {
                    api.post(EP_METODE, body);
                    return null;
                },
                ignored -> {
                    view.clearMetodeForm();
                    reload();
                },
                error -> {
                    System.err.println("[KasController] Gagal tambah metode pembayaran: " + error.getMessage());
                    if (canFallbackLocal(error)) {
                        metodeList.add(new MetodePembayaran(nextId(metodeList), nama, persen, active));
                        view.clearMetodeForm();
                        syncView();
                    } else {
                        view.showWarning(ErrorHandler.describe(error));
                    }
                });
    }

    private void handleHapusMetode() {
        int idx = view.getSelectedMetodeModelRow();
        if (idx < 0 || idx >= metodeList.size()) {
            view.showWarning("Pilih data metode pembayaran yang akan dihapus terlebih dahulu.");
            return;
        }
        MetodePembayaran target = metodeList.get(idx);
        if (countMetodeUsage(target.getKeterangan()) > 0) {
            view.showWarning("Metode ini sudah dipakai pada transaksi kas sehingga tidak dapat dihapus.\nUbah status menjadi NONAKTIF.");
            return;
        }
        if (!view.confirmAction("Konfirmasi Hapus", "Hapus data metode pembayaran \"" + target.getKeterangan() + "\"?")) {
            return;
        }

        ApiWorker.run(() -> {
                    api.delete(EP_METODE + "/" + target.getId());
                    return null;
                },
                ignored -> reload(),
                error -> {
                    System.err.println("[KasController] Gagal hapus metode pembayaran: " + error.getMessage());
                    if (canFallbackLocal(error)) {
                        metodeList.remove(idx);
                        syncView();
                    } else {
                        view.showWarning(ErrorHandler.describe(error));
                    }
                });
    }

    // ===== Event Handlers Tab 2: Kategori Kas =====

    private void handleTambahKategori() {
        String nama = safeTrim(view.getKategoriNamaInput());
        if (nama.isEmpty()) {
            view.showWarning("Nama kategori wajib diisi.");
            return;
        }
        String jenis = view.getKategoriJenisInput();
        String ket = safeTrim(view.getKategoriKetInput());
        if (ket.isEmpty()) {
            ket = "-";
        }

        JsonObject body = new JsonObject();
        body.addProperty("nama_kategori", nama);
        body.addProperty("jenis", jenis);
        body.addProperty("keterangan", ket);

        final String finalKet = ket;
        ApiWorker.run(() -> {
                    api.post(EP_KATEGORI, body);
                    return null;
                },
                ignored -> {
                    view.clearKategoriForm();
                    reload();
                },
                error -> {
                    System.err.println("[KasController] Gagal tambah kategori kas: " + error.getMessage());
                    if (canFallbackLocal(error)) {
                        kategoriList.add(new KategoriKas(nextId(kategoriList), nama, jenis, finalKet));
                        view.clearKategoriForm();
                        syncView();
                    } else {
                        view.showWarning(ErrorHandler.describe(error));
                    }
                });
    }

    private void handleHapusKategori() {
        int idx = view.getSelectedKategoriModelRow();
        if (idx < 0 || idx >= kategoriList.size()) {
            view.showWarning("Pilih data kategori kas yang akan dihapus terlebih dahulu.");
            return;
        }
        KategoriKas target = kategoriList.get(idx);
        if (computeKategoriUsage().getOrDefault(target.getNamaKategori(), 0) > 0) {
            view.showWarning("Kategori ini masih memiliki transaksi kas sehingga tidak dapat dihapus.");
            return;
        }
        if (!view.confirmAction("Konfirmasi Hapus", "Hapus data kategori kas \"" + target.getNamaKategori() + "\"?")) {
            return;
        }

        ApiWorker.run(() -> {
                    api.delete(EP_KATEGORI + "/" + target.getId());
                    return null;
                },
                ignored -> reload(),
                error -> {
                    System.err.println("[KasController] Gagal hapus kategori kas: " + error.getMessage());
                    if (canFallbackLocal(error)) {
                        kategoriList.remove(idx);
                        syncView();
                    } else {
                        view.showWarning(ErrorHandler.describe(error));
                    }
                });
    }

    // ===== Event Handlers Tab 3: Validasi Pembayaran =====

    private void handleProsesValidasi(boolean setujui) {
        int idx = view.getSelectedValidasiModelRow();
        if (idx < 0 || idx >= validasiList.size()) {
            view.showWarning("Pilih data pembayaran terlebih dahulu.");
            return;
        }
        ValidasiPembayaran target = validasiList.get(idx);
        String currentStatus = target.getStatusValidasi();
        if (!"PENDING".equalsIgnoreCase(currentStatus) && !"MENUNGGU".equalsIgnoreCase(currentStatus)) {
            view.showWarning("Hanya pembayaran berstatus PENDING/MENUNGGU yang dapat diproses.");
            return;
        }

        if (!setujui && !view.confirmAction("Konfirmasi Penolakan",
                "Tolak pembayaran " + target.getNoPembayaran() + " (" + target.getNamaTim() + ")?")) {
            return;
        }

        String validator = Session.getNama() != null ? Session.getNama() : "Bendahara";
        int validatorId = Session.getUserId() > 0 ? Session.getUserId() : 2;
        String newStatus = setujui ? "TERVALIDASI" : "DITOLAK";

        JsonObject body = new JsonObject();
        body.addProperty("status_validasi", newStatus);
        body.addProperty("id_user_validator", validatorId);

        ApiWorker.run(() -> {
                    api.put(EP_VALIDASI + "/" + target.getId(), body);
                    return null;
                },
                ignored -> {
                    reload();
                    view.showInfo("Validasi Pembayaran",
                            setujui ? "Pembayaran " + target.getNoPembayaran() + " tervalidasi.\n"
                                    + "• Status tim " + target.getNamaTim() + " → LUNAS\n"
                                    + "• Kas masuk tercatat di database."
                                    : "Pembayaran " + target.getNoPembayaran() + " ditolak.");
                },
                error -> {
                    System.err.println("[KasController] Gagal proses validasi pembayaran: " + error.getMessage());
                    if (canFallbackLocal(error)) {
                        target.setStatusValidasi(newStatus);
                        target.setValidator(validator);
                        if (setujui) {
                            String tanggal = LocalDate.now().toString();
                            String noKas = generateNoTransaksi(true, tanggal);
                            long nominal = Math.round(target.getNominal());
                            kasList.add(buildTransaksi(nextId(kasList), noKas, tanggal, jamSekarang(),
                                    K_REGISTRASI, "MASUK", target.getMetodeBayar(),
                                    "Registrasi tim " + target.getNamaTim() + " (" + target.getCabangGame() + ")",
                                    nominal, 0, findPersenAdmin(target.getMetodeBayar())));
                        }
                        syncView();
                    } else {
                        view.showWarning(ErrorHandler.describe(error));
                    }
                });
    }

    // ===== Event Handlers Tab 4: Kas Transaksi =====

    private void handleSimpanKas() {
        String tanggal = safeTrim(view.getKasTanggalInput());
        String kategori = view.getKasKategoriInput();
        String metode = view.getKasMetodeInput();
        String ket = safeTrim(view.getKasKetInput());
        long nominal = parseRupiah(view.getKasNominalInput());

        if (!tanggal.matches("\\d{4}-\\d{2}-\\d{2}")) {
            view.showWarning("Format tanggal harus yyyy-MM-dd.");
            return;
        }
        if (kategori == null || metode == null) {
            view.showWarning("Kategori dan metode wajib dipilih.");
            return;
        }
        if (ket.isEmpty()) {
            view.showWarning("Keterangan transaksi wajib diisi.");
            return;
        }
        if (nominal <= 0) {
            view.showWarning("Nominal harus lebih dari 0.");
            return;
        }

        boolean masuk = "MASUK".equalsIgnoreCase(findJenisKategori(kategori));
        String no = generateNoTransaksi(masuk, tanggal);
        String waktu = jamSekarang();

        JsonObject body = new JsonObject();
        body.addProperty("no_transaksi", no);
        body.addProperty("tanggal", tanggal);
        body.addProperty("waktu", waktu);
        body.addProperty("id_kategori_kas", findKategoriId(kategori));
        body.addProperty("id_metode_pembayaran", findMetodeId(metode));
        body.addProperty("id_user", Session.getUserId() > 0 ? Session.getUserId() : 2);
        body.addProperty("keterangan", ket);
        body.addProperty("kas_masuk", masuk ? nominal : 0);
        body.addProperty("kas_keluar", masuk ? 0 : nominal);

        ApiWorker.run(() -> {
                    api.post(EP_KAS, body);
                    return null;
                },
                ignored -> {
                    view.clearKasForm();
                    reload();
                    view.showInfo("Kas Transaksi", "Transaksi " + no + " berhasil disimpan ke database.");
                },
                error -> {
                    System.err.println("[KasController] Gagal simpan transaksi kas: " + error.getMessage());
                    if (canFallbackLocal(error)) {
                        kasList.add(buildTransaksi(nextId(kasList), no, tanggal, waktu, kategori,
                                masuk ? "MASUK" : "KELUAR", metode, ket,
                                masuk ? nominal : 0, masuk ? 0 : nominal, findPersenAdmin(metode)));
                        view.clearKasForm();
                        syncView();
                        view.showInfo("Kas Transaksi", "Transaksi " + no + " disimpan lokal (mode offline).");
                    } else {
                        view.showWarning(ErrorHandler.describe(error));
                    }
                });
    }

    private void handleHapusKas() {
        int idx = view.getSelectedKasModelRow();
        if (idx < 0 || idx >= kasList.size()) {
            view.showWarning("Pilih data transaksi kas yang akan dihapus terlebih dahulu.");
            return;
        }
        KasTransaksi target = kasList.get(idx);
        if (!view.confirmAction("Konfirmasi Hapus", "Hapus data transaksi kas \"" + target.getNoTransaksi() + "\"?")) {
            return;
        }

        ApiWorker.run(() -> {
                    api.delete(EP_KAS + "/" + target.getId());
                    return null;
                },
                ignored -> reload(),
                error -> {
                    System.err.println("[KasController] Gagal hapus transaksi kas: " + error.getMessage());
                    if (canFallbackLocal(error)) {
                        kasList.remove(idx);
                        syncView();
                    } else {
                        view.showWarning(ErrorHandler.describe(error));
                    }
                });
    }

    // ===== Data Sampel Offline =====

    private static List<MetodePembayaran> sampleMetode() {
        return List.of(
                new MetodePembayaran(1, M_TUNAI, 0.00, true),
                new MetodePembayaran(2, M_QRIS, 0.70, true),
                new MetodePembayaran(3, M_TRANSFER, 0.00, true),
                new MetodePembayaran(4, M_EWALLET, 0.70, true),
                new MetodePembayaran(5, "Kartu Kredit (EDC)", 2.00, false)
        );
    }

    private static List<KategoriKas> sampleKategori() {
        return List.of(
                new KategoriKas(1, K_REGISTRASI, "MASUK", "Pemasukan pendaftaran peserta turnamen"),
                new KategoriKas(2, K_SPONSOR, "MASUK", "Dukungan dana dari sponsor/mitra acara"),
                new KategoriKas(3, K_SALDO, "MASUK", "Alokasi kas awal dari UKM Esports"),
                new KategoriKas(4, K_HADIAH, "KELUAR", "Distribusi hadiah Juara 1, 2, 3 & MVP"),
                new KategoriKas(5, "Sewa Venue & Internet", "KELUAR", "Biaya aula, listrik, dan koneksi Wi-Fi"),
                new KategoriKas(6, K_OPERASIONAL, "KELUAR", "Konsumsi panitia, ID card, dan banner")
        );
    }

    private static List<ValidasiPembayaran> sampleValidasi() {
        List<ValidasiPembayaran> list = new ArrayList<>();
        list.add(new ValidasiPembayaran(1, "PAY-20261105-001", "Polindra Phoenix", "MLBB", M_QRIS, "2026-11-05", 150_000, "TERVALIDASI", "Muhammad Azka Syamil J."));
        list.add(new ValidasiPembayaran(2, "PAY-20261105-002", "Indramayu Garuda", "MLBB", M_TRANSFER, "2026-11-05", 150_000, "TERVALIDASI", "Muhammad Azka Syamil J."));
        list.add(new ValidasiPembayaran(3, "PAY-20261106-003", "Cyber Pantura", "MLBB", M_TUNAI, "2026-11-06", 150_000, "TERVALIDASI", "Muhammad Azka Syamil J."));
        list.add(new ValidasiPembayaran(4, "PAY-20261106-004", "Cimanuk Esports", "MLBB", M_QRIS, "2026-11-06", 150_000, "TERVALIDASI", "Muhammad Azka Syamil J."));
        list.add(new ValidasiPembayaran(5, "PAY-20261107-005", "Cantigi Knight", "MLBB", M_EWALLET, "2026-11-07", 150_000, "TERVALIDASI", "Muhammad Azka Syamil J."));
        list.add(new ValidasiPembayaran(6, "PAY-20261108-006", "Bima Sakti Squad", "MLBB", M_TRANSFER, "2026-11-08", 150_000, "TERVALIDASI", "Muhammad Azka Syamil J."));
        list.add(new ValidasiPembayaran(7, "PAY-20261109-007", "Wiralodra Vanguard", "MLBB", M_QRIS, "2026-11-09", 150_000, "PENDING", "-"));
        list.add(new ValidasiPembayaran(8, "PAY-20261110-008", "Polindra Valorant", "VAL", M_TRANSFER, "2026-11-10", 200_000, "TERVALIDASI", "Muhammad Azka Syamil J."));
        return list;
    }

    /** Data sampel buku kas (dipakai juga oleh {@link ReportController} saat offline). */
    public static List<KasTransaksi> sampleTransaksi() {
        List<KasTransaksi> l = new ArrayList<>();
        l.add(buildTransaksi(1,  "KAS-IN-20261101-001",  "2026-11-01", "09:00:00", K_SALDO,       "MASUK",  M_TRANSFER, "Saldo Awal Kas Panitia UKM Esports",       1_500_000, 0, 0.0));
        l.add(buildTransaksi(2,  "KAS-IN-20261105-002",  "2026-11-05", "10:15:20", K_REGISTRASI,  "MASUK",  M_QRIS,     "Registrasi Tim Polindra Phoenix (MLBB)",     150_000, 0, 0.70));
        l.add(buildTransaksi(3,  "KAS-IN-20261105-003",  "2026-11-05", "11:30:10", K_REGISTRASI,  "MASUK",  M_TRANSFER, "Registrasi Tim Indramayu Garuda (MLBB)",     150_000, 0, 0.0));
        l.add(buildTransaksi(4,  "KAS-IN-20261106-004",  "2026-11-06", "13:05:44", K_REGISTRASI,  "MASUK",  M_TUNAI,    "Registrasi Tim Cyber Pantura (MLBB)",        150_000, 0, 0.0));
        l.add(buildTransaksi(5,  "KAS-IN-20261106-005",  "2026-11-06", "14:20:00", K_REGISTRASI,  "MASUK",  M_QRIS,     "Registrasi Tim Cimanuk Esports (MLBB)",      150_000, 0, 0.70));
        l.add(buildTransaksi(6,  "KAS-IN-20261107-006",  "2026-11-07", "09:45:12", K_REGISTRASI,  "MASUK",  M_EWALLET,  "Registrasi Tim Cantigi Knight (MLBB)",       150_000, 0, 0.70));
        l.add(buildTransaksi(7,  "KAS-IN-20261108-007",  "2026-11-08", "16:10:05", K_REGISTRASI,  "MASUK",  M_TRANSFER, "Registrasi Tim Bima Sakti Squad (MLBB)",     150_000, 0, 0.0));
        l.add(buildTransaksi(8,  "KAS-IN-20261110-008",  "2026-11-10", "10:00:00", K_SPONSOR,     "MASUK",  M_TRANSFER, "Dana Sponsor Utama (Kopi Indramayu)",      2_000_000, 0, 0.0));
        l.add(buildTransaksi(9,  "KAS-IN-20261110-009",  "2026-11-10", "14:12:30", K_REGISTRASI,  "MASUK",  M_TRANSFER, "Registrasi Tim Polindra Valorant (VAL)",     200_000, 0, 0.0));
        l.add(buildTransaksi(10, "KAS-OUT-20261112-010", "2026-11-12", "15:00:00", "Sewa Venue & Internet", "KELUAR", M_TRANSFER, "DP Sewa Aula & Paket Internet Dedicated", 0, 850_000, 0.0));
        l.add(buildTransaksi(11, "KAS-OUT-20261114-011", "2026-11-14", "08:30:00", K_OPERASIONAL, "KELUAR", M_TUNAI,    "Cetak Banner, ID Card & Konsumsi Week 1",          0, 425_000, 0.0));
        l.add(buildTransaksi(12, "KAS-OUT-20261206-012", "2026-12-06", "12:00:00", K_HADIAH,      "KELUAR", M_TRANSFER, "Alokasi Dana Prize Pool MLBB S1",                  0, 1_500_000, 0.0));
        return l;
    }

    private static KasTransaksi buildTransaksi(int id, String no, String tanggal, String waktu,
                                               String kategori, String jenis, String metode, String ket,
                                               long masuk, long keluar, double persenAdmin) {
        long admin = masuk > 0 ? Math.round(masuk * persenAdmin / 100.0) : 0;
        long bersih = masuk - admin - keluar;
        return new KasTransaksi(id, no, tanggal, waktu, kategori, jenis, metode, ket, masuk, keluar, admin, bersih);
    }

    // ===== Helper =====

    private boolean canFallbackLocal(Exception error) {
        if (Session.isOfflineMode()) {
            return true;
        }
        return sampleMode ? ErrorHandler.canUseSampleData(error) : ErrorHandler.isServiceUnavailable(error);
    }

    private Map<String, Integer> computeKategoriUsage() {
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (KasTransaksi t : kasList) {
            counts.merge(t.getNamaKategori(), 1, Integer::sum);
        }
        return counts;
    }

    private int countMetodeUsage(String namaMetode) {
        int n = 0;
        for (KasTransaksi t : kasList) {
            if (namaMetode.equals(t.getMetodePembayaran())) n++;
        }
        return n;
    }

    private double findPersenAdmin(String namaMetode) {
        for (MetodePembayaran m : metodeList) {
            if (namaMetode.equals(m.getKeterangan())) return m.getBebanPersen();
        }
        return 0.0;
    }

    private String findJenisKategori(String namaKategori) {
        for (KategoriKas k : kategoriList) {
            if (namaKategori.equals(k.getNamaKategori())) return k.getJenis();
        }
        return "MASUK";
    }

    private int findKategoriId(String namaKategori) {
        for (KategoriKas k : kategoriList) {
            if (namaKategori.equals(k.getNamaKategori())) return k.getId();
        }
        return 1;
    }

    private int findMetodeId(String namaMetode) {
        for (MetodePembayaran m : metodeList) {
            if (namaMetode.equals(m.getKeterangan())) return m.getId();
        }
        return 1;
    }

    private String generateNoTransaksi(boolean masuk, String tanggal) {
        String prefix = masuk ? "KAS-IN-" : "KAS-OUT-";
        int seq = 0;
        for (KasTransaksi t : kasList) {
            if (t.getNoTransaksi().startsWith(prefix)) seq++;
        }
        return prefix + tanggal.replace("-", "") + "-" + String.format("%03d", seq + 1);
    }

    private static <T extends com.sipeka.client.model.Identifiable> int nextId(List<T> items) {
        return items.stream().mapToInt(com.sipeka.client.model.Identifiable::getId).max().orElse(0) + 1;
    }

    private static <T> List<T> nonNull(List<T> list) {
        return list != null ? list : new ArrayList<>();
    }

    private static String safeTrim(String s) {
        return s == null ? "" : s.trim();
    }

    private static long parseRupiah(String s) {
        String digits = s == null ? "" : s.replaceAll("[^0-9]", "");
        return digits.isEmpty() ? 0L : Long.parseLong(digits);
    }

    private static String jamSekarang() {
        return LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"));
    }

    private record KasSnapshot(
            List<MetodePembayaran> metode,
            List<KategoriKas> kategori,
            List<ValidasiPembayaran> validasi,
            List<KasTransaksi> kas) {
    }
}
