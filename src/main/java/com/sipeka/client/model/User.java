package com.sipeka.client.model;

import com.google.gson.annotations.SerializedName;

/**
 * Entitas tabel user (/api/user). Field password hanya dikirim (tidak pernah ditampilkan);
 * bernilai null = tidak diubah (Gson tidak menyerialisasi field null).
 */
public class User implements Identifiable {
    @SerializedName(value = "id", alternate = {"id_user"})
    private int id;

    @SerializedName("id_role")
    private int idRole;

    @SerializedName("nama_role")
    private String namaRole;

    @SerializedName("username")
    private String username;

    @SerializedName("password")
    private String password;

    @SerializedName(value = "nama", alternate = {"nama_lengkap"})
    private String namaLengkap;

    @SerializedName("email")
    private String email;

    @SerializedName("active")
    private Boolean active;

    @SerializedName("akses_kas")
    private Boolean aksesKas;

    public User() {
        // Dibutuhkan oleh Gson
    }

    /** Copy constructor (tanpa password). */
    public User(User source) {
        this.id = source.id;
        this.idRole = source.idRole;
        this.namaRole = source.namaRole;
        this.username = source.username;
        this.namaLengkap = source.namaLengkap;
        this.email = source.email;
        this.active = source.active;
        this.aksesKas = source.aksesKas;
    }

    /** Akun dianggap aktif kecuali server secara eksplisit mengirim active = false. */
    public boolean isActiveAccount() {
        return !Boolean.FALSE.equals(active);
    }

    @Override
    public String toString() {
        return username;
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

    public int getIdRole() {
        return idRole;
    }

    public void setIdRole(int idRole) {
        this.idRole = idRole;
    }

    public String getNamaRole() {
        return namaRole;
    }

    public void setNamaRole(String namaRole) {
        this.namaRole = namaRole;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getNamaLengkap() {
        return namaLengkap;
    }

    public void setNamaLengkap(String namaLengkap) {
        this.namaLengkap = namaLengkap;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public Boolean getActive() {
        return active;
    }

    public void setActive(Boolean active) {
        this.active = active;
    }

    public Boolean getAksesKas() {
        return aksesKas;
    }

    public void setAksesKas(Boolean aksesKas) {
        this.aksesKas = aksesKas;
    }
}
