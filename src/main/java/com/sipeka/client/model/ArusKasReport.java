package com.sipeka.client.model;

import com.google.gson.annotations.SerializedName;

import java.util.Collections;
import java.util.List;

/**
 * Model respons JSON untuk GET /api/report/arus-kas (selaras dengan ReportService.php).
 */
public class ArusKasReport {
    @SerializedName("ringkasan")
    private Ringkasan ringkasan;

    @SerializedName("per_kategori")
    private List<KategoriRekap> perKategori;

    @SerializedName(value = "transaksi", alternate = {"items"})
    private List<KasTransaksi> transaksi;

    public Ringkasan getRingkasan() {
        return ringkasan;
    }

    public List<KategoriRekap> getPerKategori() {
        return perKategori != null ? perKategori : Collections.emptyList();
    }

    public List<KasTransaksi> getTransaksi() {
        return transaksi != null ? transaksi : Collections.emptyList();
    }

    public static class Ringkasan {
        @SerializedName("total_transaksi")
        private int totalTransaksi;

        @SerializedName("total_pemasukan")
        private double totalPemasukan;

        @SerializedName("total_pengeluaran")
        private double totalPengeluaran;

        @SerializedName("total_biaya_admin")
        private double totalBiayaAdmin;

        @SerializedName("saldo_akhir")
        private double saldoAkhir;

        public int getTotalTransaksi() { return totalTransaksi; }
        public double getTotalPemasukan() { return totalPemasukan; }
        public double getTotalPengeluaran() { return totalPengeluaran; }
        public double getTotalBiayaAdmin() { return totalBiayaAdmin; }
        public double getSaldoAkhir() { return saldoAkhir; }
    }

    public static class KategoriRekap {
        @SerializedName("id")
        private int id;

        @SerializedName("nama_kategori")
        private String namaKategori;

        @SerializedName("jenis")
        private String jenis;

        @SerializedName("jumlah_transaksi")
        private int jumlahTransaksi;

        @SerializedName("total_masuk")
        private double totalMasuk;

        @SerializedName("total_keluar")
        private double totalKeluar;

        @SerializedName("total_bersih")
        private double totalBersih;

        public int getId() { return id; }
        public String getNamaKategori() { return namaKategori != null ? namaKategori : ""; }
        public String getJenis() { return jenis != null ? jenis : ""; }
        public int getJumlahTransaksi() { return jumlahTransaksi; }
        public double getTotalMasuk() { return totalMasuk; }
        public double getTotalKeluar() { return totalKeluar; }
        public double getTotalBersih() { return totalBersih; }
    }
}
