package com.sipeka.client.model;

import com.google.gson.annotations.SerializedName;

/**
 * Entitas tabel validasi_pembayaran beserta kolom join dari /api/validasi-pembayaran.
 */
public class ValidasiPembayaran implements Identifiable {
    @SerializedName(value = "id", alternate = {"id_validasi"})
    private int id;

    @SerializedName("no_pembayaran")
    private String noPembayaran;

    @SerializedName("id_tim")
    private Integer idTim;

    @SerializedName("nama_tim")
    private String namaTim;

    @SerializedName("cabang_game")
    private String cabangGame;

    @SerializedName("id_metode_pembayaran")
    private Integer idMetodePembayaran;

    @SerializedName("metode_bayar")
    private String metodeBayar;

    @SerializedName("tanggal_bayar")
    private String tanggalBayar;

    @SerializedName("nominal")
    private double nominal;

    @SerializedName("status_validasi")
    private String statusValidasi;

    @SerializedName("id_user_validator")
    private Integer idUserValidator;

    @SerializedName("validator")
    private String validator;

    public ValidasiPembayaran() {
        // Dibutuhkan oleh Gson
    }

    public ValidasiPembayaran(int id, String noPembayaran, String namaTim, String cabangGame,
                              String metodeBayar, String tanggalBayar, double nominal,
                              String statusValidasi, String validator) {
        this.id = id;
        this.noPembayaran = noPembayaran;
        this.namaTim = namaTim;
        this.cabangGame = cabangGame;
        this.metodeBayar = metodeBayar;
        this.tanggalBayar = tanggalBayar;
        this.nominal = nominal;
        this.statusValidasi = statusValidasi;
        this.validator = validator;
    }

    @Override
    public int getId() {
        return id;
    }

    @Override
    public void setId(int id) {
        this.id = id;
    }

    public String getNoPembayaran() {
        return noPembayaran != null ? noPembayaran : "";
    }

    public void setNoPembayaran(String noPembayaran) {
        this.noPembayaran = noPembayaran;
    }

    public Integer getIdTim() {
        return idTim;
    }

    public void setIdTim(Integer idTim) {
        this.idTim = idTim;
    }

    public String getNamaTim() {
        return namaTim != null ? namaTim : "";
    }

    public void setNamaTim(String namaTim) {
        this.namaTim = namaTim;
    }

    public String getCabangGame() {
        return cabangGame != null ? cabangGame : "";
    }

    public void setCabangGame(String cabangGame) {
        this.cabangGame = cabangGame;
    }

    public Integer getIdMetodePembayaran() {
        return idMetodePembayaran;
    }

    public void setIdMetodePembayaran(Integer idMetodePembayaran) {
        this.idMetodePembayaran = idMetodePembayaran;
    }

    public String getMetodeBayar() {
        return metodeBayar != null ? metodeBayar : "";
    }

    public void setMetodeBayar(String metodeBayar) {
        this.metodeBayar = metodeBayar;
    }

    public String getTanggalBayar() {
        return tanggalBayar != null ? tanggalBayar : "";
    }

    public void setTanggalBayar(String tanggalBayar) {
        this.tanggalBayar = tanggalBayar;
    }

    public double getNominal() {
        return nominal;
    }

    public void setNominal(double nominal) {
        this.nominal = nominal;
    }

    public String getStatusValidasi() {
        return statusValidasi != null ? statusValidasi : "PENDING";
    }

    public void setStatusValidasi(String statusValidasi) {
        this.statusValidasi = statusValidasi;
    }

    public Integer getIdUserValidator() {
        return idUserValidator;
    }

    public void setIdUserValidator(Integer idUserValidator) {
        this.idUserValidator = idUserValidator;
    }

    public String getValidator() {
        return validator != null && !validator.isBlank() ? validator : "-";
    }

    public void setValidator(String validator) {
        this.validator = validator;
    }
}
