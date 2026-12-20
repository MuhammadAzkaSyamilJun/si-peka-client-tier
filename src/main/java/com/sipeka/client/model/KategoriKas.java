package com.sipeka.client.model;

import com.google.gson.annotations.SerializedName;

/**
 * Entitas tabel kategori_kas (/api/kategori-kas).
 */
public class KategoriKas implements Identifiable {
    @SerializedName(value = "id", alternate = {"id_kategori_kas"})
    private int id;

    @SerializedName("nama_kategori")
    private String namaKategori;

    @SerializedName("jenis")
    private String jenis;

    @SerializedName("keterangan")
    private String keterangan;

    public KategoriKas() {
        // Dibutuhkan oleh Gson
    }

    public KategoriKas(int id, String namaKategori, String jenis, String keterangan) {
        this.id = id;
        this.namaKategori = namaKategori;
        this.jenis = jenis;
        this.keterangan = keterangan;
    }

    @Override
    public String toString() {
        return namaKategori != null ? namaKategori : "";
    }

    @Override
    public int getId() {
        return id;
    }

    @Override
    public void setId(int id) {
        this.id = id;
    }

    public String getNamaKategori() {
        return namaKategori != null ? namaKategori : "";
    }

    public void setNamaKategori(String namaKategori) {
        this.namaKategori = namaKategori;
    }

    public String getJenis() {
        return jenis != null ? jenis : "MASUK";
    }

    public void setJenis(String jenis) {
        this.jenis = jenis;
    }

    public String getKeterangan() {
        return keterangan != null ? keterangan : "";
    }

    public void setKeterangan(String keterangan) {
        this.keterangan = keterangan;
    }
}
