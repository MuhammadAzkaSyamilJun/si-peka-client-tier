package com.sipeka.client.model;

import com.google.gson.annotations.SerializedName;

/**
 * Entitas tabel metode_pembayaran (/api/metode-pembayaran).
 */
public class MetodePembayaran implements Identifiable {
    @SerializedName(value = "id", alternate = {"id_metode_pembayaran"})
    private int id;

    @SerializedName("keterangan")
    private String keterangan;

    @SerializedName("beban_persen")
    private double bebanPersen;

    @SerializedName("active")
    private boolean active = true;

    public MetodePembayaran() {
        // Dibutuhkan oleh Gson
    }

    public MetodePembayaran(int id, String keterangan, double bebanPersen, boolean active) {
        this.id = id;
        this.keterangan = keterangan;
        this.bebanPersen = bebanPersen;
        this.active = active;
    }

    @Override
    public String toString() {
        return keterangan != null ? keterangan : "";
    }

    @Override
    public int getId() {
        return id;
    }

    @Override
    public void setId(int id) {
        this.id = id;
    }

    public String getKeterangan() {
        return keterangan != null ? keterangan : "";
    }

    public void setKeterangan(String keterangan) {
        this.keterangan = keterangan;
    }

    public double getBebanPersen() {
        return bebanPersen;
    }

    public void setBebanPersen(double bebanPersen) {
        this.bebanPersen = bebanPersen;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public String getStatusLabel() {
        return active ? "AKTIF" : "NONAKTIF";
    }
}
