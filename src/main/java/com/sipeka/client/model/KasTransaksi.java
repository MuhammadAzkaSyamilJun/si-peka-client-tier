package com.sipeka.client.model;

import com.google.gson.annotations.SerializedName;

/**
 * Entitas tabel kas_transaksi beserta kolom join dari /api/kas dan /api/report/arus-kas.
 */
public class KasTransaksi implements Identifiable {
    @SerializedName(value = "id", alternate = {"id_kas"})
    private int id;

    @SerializedName("no_transaksi")
    private String noTransaksi;

    @SerializedName("tanggal")
    private String tanggal;

    @SerializedName("waktu")
    private String waktu;

    @SerializedName("id_kategori_kas")
    private Integer idKategoriKas;

    @SerializedName("nama_kategori")
    private String namaKategori;

    @SerializedName("jenis")
    private String jenis;

    @SerializedName("id_metode_pembayaran")
    private Integer idMetodePembayaran;

    @SerializedName("metode_pembayaran")
    private String metodePembayaran;

    @SerializedName("beban_persen")
    private double bebanPersen;

    @SerializedName("id_validasi")
    private Integer idValidasi;

    @SerializedName("id_user")
    private Integer idUser;

    @SerializedName("pencatat")
    private String pencatat;

    @SerializedName("keterangan")
    private String keterangan;

    @SerializedName("kas_masuk")
    private double kasMasuk;

    @SerializedName("kas_keluar")
    private double kasKeluar;

    @SerializedName("biaya_admin")
    private double biayaAdmin;

    @SerializedName("nominal_bersih")
    private double nominalBersih;

    public KasTransaksi() {
        // Dibutuhkan oleh Gson
    }

    public KasTransaksi(int id, String noTransaksi, String tanggal, String waktu,
                        String namaKategori, String jenis, String metodePembayaran,
                        String keterangan, double kasMasuk, double kasKeluar,
                        double biayaAdmin, double nominalBersih) {
        this.id = id;
        this.noTransaksi = noTransaksi;
        this.tanggal = tanggal;
        this.waktu = waktu;
        this.namaKategori = namaKategori;
        this.jenis = jenis;
        this.metodePembayaran = metodePembayaran;
        this.keterangan = keterangan;
        this.kasMasuk = kasMasuk;
        this.kasKeluar = kasKeluar;
        this.biayaAdmin = biayaAdmin;
        this.nominalBersih = nominalBersih;
    }

    public String getTanggalWaktu() {
        String t = tanggal != null ? tanggal : "";
        String w = waktu != null ? waktu : "";
        return w.isBlank() ? t : t + " " + w;
    }

    @Override
    public int getId() {
        return id;
    }

    @Override
    public void setId(int id) {
        this.id = id;
    }

    public String getNoTransaksi() {
        return noTransaksi != null ? noTransaksi : "";
    }

    public void setNoTransaksi(String noTransaksi) {
        this.noTransaksi = noTransaksi;
    }

    public String getTanggal() {
        return tanggal != null ? tanggal : "";
    }

    public void setTanggal(String tanggal) {
        this.tanggal = tanggal;
    }

    public String getWaktu() {
        return waktu != null ? waktu : "";
    }

    public void setWaktu(String waktu) {
        this.waktu = waktu;
    }

    public Integer getIdKategoriKas() {
        return idKategoriKas;
    }

    public void setIdKategoriKas(Integer idKategoriKas) {
        this.idKategoriKas = idKategoriKas;
    }

    public String getNamaKategori() {
        return namaKategori != null ? namaKategori : "";
    }

    public void setNamaKategori(String namaKategori) {
        this.namaKategori = namaKategori;
    }

    public String getJenis() {
        if (jenis != null && !jenis.isBlank()) {
            return jenis;
        }
        return kasMasuk > 0 ? "MASUK" : "KELUAR";
    }

    public void setJenis(String jenis) {
        this.jenis = jenis;
    }

    public Integer getIdMetodePembayaran() {
        return idMetodePembayaran;
    }

    public void setIdMetodePembayaran(Integer idMetodePembayaran) {
        this.idMetodePembayaran = idMetodePembayaran;
    }

    public String getMetodePembayaran() {
        return metodePembayaran != null ? metodePembayaran : "";
    }

    public void setMetodePembayaran(String metodePembayaran) {
        this.metodePembayaran = metodePembayaran;
    }

    public double getBebanPersen() {
        return bebanPersen;
    }

    public void setBebanPersen(double bebanPersen) {
        this.bebanPersen = bebanPersen;
    }

    public Integer getIdValidasi() {
        return idValidasi;
    }

    public void setIdValidasi(Integer idValidasi) {
        this.idValidasi = idValidasi;
    }

    public Integer getIdUser() {
        return idUser;
    }

    public void setIdUser(Integer idUser) {
        this.idUser = idUser;
    }

    public String getPencatat() {
        return pencatat != null ? pencatat : "";
    }

    public void setPencatat(String pencatat) {
        this.pencatat = pencatat;
    }

    public String getKeterangan() {
        return keterangan != null ? keterangan : "";
    }

    public void setKeterangan(String keterangan) {
        this.keterangan = keterangan;
    }

    public double getKasMasuk() {
        return kasMasuk;
    }

    public void setKasMasuk(double kasMasuk) {
        this.kasMasuk = kasMasuk;
    }

    public double getKasKeluar() {
        return kasKeluar;
    }

    public void setKasKeluar(double kasKeluar) {
        this.kasKeluar = kasKeluar;
    }

    public double getBiayaAdmin() {
        return biayaAdmin;
    }

    public void setBiayaAdmin(double biayaAdmin) {
        this.biayaAdmin = biayaAdmin;
    }

    public double getNominalBersih() {
        return nominalBersih;
    }

    public void setNominalBersih(double nominalBersih) {
        this.nominalBersih = nominalBersih;
    }
}
