package com.sipeka.client.model;

import com.google.gson.annotations.SerializedName;

import java.math.BigDecimal;

/**
 * Entitas tabel cabang_game (/api/cabang-game).
 */
public class CabangGame implements Identifiable {
    @SerializedName(value = "id", alternate = {"id_cabang"})
    private int id;

    @SerializedName("nama_game")
    private String namaGame;

    @SerializedName("singkatan")
    private String singkatan;

    @SerializedName("ukuran_tim_inti")
    private int ukuranTimInti;

    @SerializedName("biaya_registrasi")
    private BigDecimal biayaRegistrasi;

    @SerializedName("active")
    private Boolean active = Boolean.TRUE;

    public CabangGame() {
        // Dibutuhkan oleh Gson
    }

    public CabangGame(int id, String namaGame, String singkatan, int ukuranTimInti, BigDecimal biayaRegistrasi) {
        this.id = id;
        this.namaGame = namaGame;
        this.singkatan = singkatan;
        this.ukuranTimInti = ukuranTimInti;
        this.biayaRegistrasi = biayaRegistrasi;
        this.active = Boolean.TRUE;
    }

    @Override
    public String toString() {
        return singkatan == null || singkatan.isBlank() ? namaGame : singkatan + " - " + namaGame;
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

    public String getNamaGame() {
        return namaGame;
    }

    public void setNamaGame(String namaGame) {
        this.namaGame = namaGame;
    }

    public String getSingkatan() {
        return singkatan;
    }

    public void setSingkatan(String singkatan) {
        this.singkatan = singkatan;
    }

    public int getUkuranTimInti() {
        return ukuranTimInti;
    }

    public void setUkuranTimInti(int ukuranTimInti) {
        this.ukuranTimInti = ukuranTimInti;
    }

    public BigDecimal getBiayaRegistrasi() {
        return biayaRegistrasi;
    }

    public void setBiayaRegistrasi(BigDecimal biayaRegistrasi) {
        this.biayaRegistrasi = biayaRegistrasi;
    }

    public Boolean getActive() {
        return active;
    }

    public void setActive(Boolean active) {
        this.active = active;
    }
}
