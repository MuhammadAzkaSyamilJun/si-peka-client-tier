package com.sipeka.client.model;

import com.google.gson.annotations.SerializedName;

/**
 * Entitas tabel pemain (roster inti & cadangan per tim, /api/pemain).
 */
public class Pemain implements Identifiable {
    public static final String STATUS_INTI = "INTI";
    public static final String STATUS_CADANGAN = "CADANGAN";

    @SerializedName(value = "id", alternate = {"id_pemain"})
    private int id;

    @SerializedName("id_tim")
    private int idTim;

    @SerializedName("nama_tim")
    private String namaTim;

    @SerializedName("nickname")
    private String nickname;

    @SerializedName("nama_lengkap")
    private String namaLengkap;

    @SerializedName("role_ingame")
    private String roleIngame;

    @SerializedName("is_inti")
    private Boolean isInti;

    @SerializedName("status_pemain")
    private String statusPemain;

    public Pemain() {
        // Dibutuhkan oleh Gson
    }

    public Pemain(int id, int idTim, String namaTim, String nickname,
                  String namaLengkap, String roleIngame, String statusPemain) {
        this.id = id;
        this.idTim = idTim;
        this.namaTim = namaTim;
        this.nickname = nickname;
        this.namaLengkap = namaLengkap;
        this.roleIngame = roleIngame;
        setStatusPemain(statusPemain);
    }

    @Override
    public String toString() {
        return nickname;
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

    public int getIdTim() {
        return idTim;
    }

    public void setIdTim(int idTim) {
        this.idTim = idTim;
    }

    public String getNamaTim() {
        return namaTim;
    }

    public void setNamaTim(String namaTim) {
        this.namaTim = namaTim;
    }

    public String getNickname() {
        return nickname;
    }

    public void setNickname(String nickname) {
        this.nickname = nickname;
    }

    public String getNamaLengkap() {
        return namaLengkap;
    }

    public void setNamaLengkap(String namaLengkap) {
        this.namaLengkap = namaLengkap;
    }

    public String getRoleIngame() {
        return roleIngame;
    }

    public void setRoleIngame(String roleIngame) {
        this.roleIngame = roleIngame;
    }

    public Boolean getIsInti() {
        if (isInti != null) {
            return isInti;
        }
        return !STATUS_CADANGAN.equalsIgnoreCase(statusPemain);
    }

    public void setIsInti(Boolean isInti) {
        this.isInti = isInti;
        if (isInti != null) {
            this.statusPemain = isInti ? STATUS_INTI : STATUS_CADANGAN;
        }
    }

    public String getStatusPemain() {
        if (statusPemain != null && !statusPemain.isBlank()) {
            return statusPemain;
        }
        return Boolean.FALSE.equals(isInti) ? STATUS_CADANGAN : STATUS_INTI;
    }

    public void setStatusPemain(String statusPemain) {
        this.statusPemain = statusPemain;
        this.isInti = !STATUS_CADANGAN.equalsIgnoreCase(statusPemain);
    }
}
