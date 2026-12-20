package com.sipeka.client.model;

import com.google.gson.annotations.SerializedName;

/**
 * Entitas tabel tim (/api/tim). Tim baru selalu berstatus BELUM_LUNAS dan belum layak tanding;
 * status berubah otomatis saat Bendahara memvalidasi pembayaran (modul Kas).
 */
public class Tim implements Identifiable {
    public static final String STATUS_BELUM_LUNAS = "BELUM_LUNAS";
    public static final String STATUS_LUNAS = "LUNAS";

    @SerializedName(value = "id", alternate = {"id_tim"})
    private int id;

    @SerializedName(value = "id_game", alternate = {"id_cabang"})
    private int idCabang;

    @SerializedName(value = "singkatan_game", alternate = {"nama_cabang", "singkatan_cabang", "cabang_game"})
    private String namaCabang;

    @SerializedName("nama_tim")
    private String namaTim;

    @SerializedName(value = "singkatan_tim", alternate = {"tag"})
    private String tag;

    @SerializedName(value = "kapten", alternate = {"nama_kapten"})
    private String namaKapten;

    @SerializedName("kontak")
    private String kontak;

    @SerializedName("status_bayar")
    private String statusBayar;

    @SerializedName("active")
    private Boolean active;

    public Tim() {
        // Dibutuhkan oleh Gson
    }

    public Tim(int id, int idCabang, String namaCabang, String namaTim, String tag,
               String namaKapten, String kontak, String statusBayar, Boolean active) {
        this.id = id;
        this.idCabang = idCabang;
        this.namaCabang = namaCabang;
        this.namaTim = namaTim;
        this.tag = tag;
        this.namaKapten = namaKapten;
        this.kontak = kontak;
        this.statusBayar = statusBayar;
        this.active = active;
    }

    public boolean isLayakTanding() {
        return Boolean.TRUE.equals(active);
    }

    @Override
    public String toString() {
        return tag == null || tag.isBlank() ? namaTim : namaTim + " [" + tag + "]";
    }

    // ===== Getter & Setter =====

    @Override
    public int getId() {
        return id;
    }

    @Override
    public void setId(int id) {
        this.id = id;
    }

    public int getIdCabang() {
        return idCabang;
    }

    public void setIdCabang(int idCabang) {
        this.idCabang = idCabang;
    }

    public String getNamaCabang() {
        return namaCabang;
    }

    public void setNamaCabang(String namaCabang) {
        this.namaCabang = namaCabang;
    }

    public String getNamaTim() {
        return namaTim;
    }

    public void setNamaTim(String namaTim) {
        this.namaTim = namaTim;
    }

    public String getTag() {
        return tag;
    }

    public void setTag(String tag) {
        this.tag = tag;
    }

    public String getNamaKapten() {
        return namaKapten;
    }

    public void setNamaKapten(String namaKapten) {
        this.namaKapten = namaKapten;
    }

    public String getKontak() {
        return kontak;
    }

    public void setKontak(String kontak) {
        this.kontak = kontak;
    }

    public String getStatusBayar() {
        return statusBayar;
    }

    public void setStatusBayar(String statusBayar) {
        this.statusBayar = statusBayar;
    }

    public Boolean getActive() {
        return active;
    }

    public void setActive(Boolean active) {
        this.active = active;
    }
}
