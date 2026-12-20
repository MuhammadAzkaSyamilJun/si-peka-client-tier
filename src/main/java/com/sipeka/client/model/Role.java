package com.sipeka.client.model;

import com.google.gson.annotations.SerializedName;

/**
 * Entitas tabel role (/api/role).
 */
public class Role implements Identifiable {
    @SerializedName(value = "id", alternate = {"id_role"})
    private int id;

    @SerializedName("nama_role")
    private String namaRole;

    @SerializedName("akses_kas")
    private boolean aksesKas;

    @SerializedName("deskripsi")
    private String deskripsi;

    public Role() {
        // Dibutuhkan oleh Gson
    }

    public Role(int id, String namaRole, boolean aksesKas, String deskripsi) {
        this.id = id;
        this.namaRole = namaRole;
        this.aksesKas = aksesKas;
        this.deskripsi = deskripsi;
    }

    @Override
    public String toString() {
        return namaRole;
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

    public String getNamaRole() {
        return namaRole;
    }

    public void setNamaRole(String namaRole) {
        this.namaRole = namaRole;
    }

    public boolean isAksesKas() {
        return aksesKas;
    }

    public void setAksesKas(boolean aksesKas) {
        this.aksesKas = aksesKas;
    }

    public String getDeskripsi() {
        return deskripsi;
    }

    public void setDeskripsi(String deskripsi) {
        this.deskripsi = deskripsi;
    }
}
