package com.sipeka.client.model;

import com.google.gson.annotations.SerializedName;

/**
 * Entitas tabel fase_kompetisi (Regular Season Liga &amp; Babak Playoffs).
 */
public class FaseKompetisi implements Identifiable {
    @SerializedName(value = "id_fase", alternate = {"id"})
    private int id;

    @SerializedName("id_turnamen")
    private int idTurnamen;

    @SerializedName("nama_turnamen")
    private String namaTurnamen;

    @SerializedName("nama_game")
    private String namaGame;

    @SerializedName("singkatan_game")
    private String singkatanGame;

    @SerializedName("nama_fase")
    private String namaFase;

    @SerializedName("tipe_fase")
    private String tipeFase;

    @SerializedName("urutan")
    private int urutan;

    @SerializedName("status")
    private String status;

    public FaseKompetisi() {
        // Dibutuhkan oleh Gson
    }

    public FaseKompetisi(int id, int idTurnamen, String namaTurnamen, String namaFase,
                         String tipeFase, int urutan, String status) {
        this.id = id;
        this.idTurnamen = idTurnamen;
        this.namaTurnamen = namaTurnamen;
        this.namaFase = namaFase;
        this.tipeFase = tipeFase;
        this.urutan = urutan;
        this.status = status;
    }

    @Override
    public int getId() {
        return id;
    }

    @Override
    public void setId(int id) {
        this.id = id;
    }

    public int getIdTurnamen() {
        return idTurnamen;
    }

    public void setIdTurnamen(int idTurnamen) {
        this.idTurnamen = idTurnamen;
    }

    public String getNamaTurnamen() {
        return namaTurnamen;
    }

    public void setNamaTurnamen(String namaTurnamen) {
        this.namaTurnamen = namaTurnamen;
    }

    public String getNamaGame() {
        return namaGame;
    }

    public void setNamaGame(String namaGame) {
        this.namaGame = namaGame;
    }

    public String getSingkatanGame() {
        return singkatanGame;
    }

    public void setSingkatanGame(String singkatanGame) {
        this.singkatanGame = singkatanGame;
    }

    public String getNamaFase() {
        return namaFase;
    }

    public void setNamaFase(String namaFase) {
        this.namaFase = namaFase;
    }

    public String getTipeFase() {
        return tipeFase;
    }

    public void setTipeFase(String tipeFase) {
        this.tipeFase = tipeFase;
    }

    public int getUrutan() {
        return urutan;
    }

    public void setUrutan(int urutan) {
        this.urutan = urutan;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    @Override
    public String toString() {
        if (namaFase != null && !namaFase.isBlank()) {
            return namaTurnamen != null && !namaTurnamen.isBlank()
                    ? namaTurnamen + " - " + namaFase
                    : namaFase;
        }
        return "Fase #" + id;
    }
}
