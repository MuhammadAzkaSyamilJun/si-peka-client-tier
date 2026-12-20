package com.sipeka.client.model;

import com.google.gson.annotations.SerializedName;

/**
 * Entitas tabel klasemen (peringkat liga per fase &amp; status kelolosan playoff).
 */
public class Klasemen implements Identifiable {
    @SerializedName(value = "id_klasemen", alternate = {"id"})
    private int id;

    @SerializedName("id_fase")
    private int idFase;

    @SerializedName("nama_fase")
    private String namaFase;

    @SerializedName("tipe_fase")
    private String tipeFase;

    @SerializedName("id_turnamen")
    private int idTurnamen;

    @SerializedName("nama_turnamen")
    private String namaTurnamen;

    @SerializedName("lokasi")
    private String lokasi;

    @SerializedName("poin_menang")
    private int poinMenang;

    @SerializedName("top_lolos_playoff")
    private int topLolosPlayoff;

    @SerializedName("id_tim")
    private int idTim;

    @SerializedName("nama_tim")
    private String namaTim;

    @SerializedName(value = "singkatan_tim", alternate = {"tag"})
    private String singkatanTim;

    @SerializedName("main")
    private int main;

    @SerializedName("menang")
    private int menang;

    @SerializedName("kalah")
    private int kalah;

    @SerializedName("game_win")
    private int gameWin;

    @SerializedName("game_lose")
    private int gameLose;

    @SerializedName("net_game_win")
    private int netGameWin;

    @SerializedName("poin")
    private int poin;

    @SerializedName("poin_hitung")
    private int poinHitung;

    public Klasemen() {
        // Dibutuhkan oleh Gson
    }

    public Klasemen(int id, int idFase, int idTim, String namaTim, int main, int menang, int kalah,
                    int gameWin, int gameLose, int netGameWin, int poin, int topLolosPlayoff) {
        this.id = id;
        this.idFase = idFase;
        this.idTim = idTim;
        this.namaTim = namaTim;
        this.main = main;
        this.menang = menang;
        this.kalah = kalah;
        this.gameWin = gameWin;
        this.gameLose = gameLose;
        this.netGameWin = netGameWin;
        this.poin = poin;
        this.topLolosPlayoff = topLolosPlayoff;
    }

    @Override
    public int getId() {
        return id;
    }

    @Override
    public void setId(int id) {
        this.id = id;
    }

    public int getIdFase() {
        return idFase;
    }

    public void setIdFase(int idFase) {
        this.idFase = idFase;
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

    public String getLokasi() {
        return lokasi;
    }

    public void setLokasi(String lokasi) {
        this.lokasi = lokasi;
    }

    public int getPoinMenang() {
        return poinMenang;
    }

    public void setPoinMenang(int poinMenang) {
        this.poinMenang = poinMenang;
    }

    public int getTopLolosPlayoff() {
        return topLolosPlayoff;
    }

    public void setTopLolosPlayoff(int topLolosPlayoff) {
        this.topLolosPlayoff = topLolosPlayoff;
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

    public String getSingkatanTim() {
        return singkatanTim;
    }

    public void setSingkatanTim(String singkatanTim) {
        this.singkatanTim = singkatanTim;
    }

    public int getMain() {
        return main;
    }

    public void setMain(int main) {
        this.main = main;
    }

    public int getMenang() {
        return menang;
    }

    public void setMenang(int menang) {
        this.menang = menang;
    }

    public int getKalah() {
        return kalah;
    }

    public void setKalah(int kalah) {
        this.kalah = kalah;
    }

    public int getGameWin() {
        return gameWin;
    }

    public void setGameWin(int gameWin) {
        this.gameWin = gameWin;
    }

    public int getGameLose() {
        return gameLose;
    }

    public void setGameLose(int gameLose) {
        this.gameLose = gameLose;
    }

    public int getNetGameWin() {
        return netGameWin;
    }

    public void setNetGameWin(int netGameWin) {
        this.netGameWin = netGameWin;
    }

    public int getPoin() {
        return poin;
    }

    public void setPoin(int poin) {
        this.poin = poin;
    }

    public int getPoinHitung() {
        return poinHitung;
    }

    public void setPoinHitung(int poinHitung) {
        this.poinHitung = poinHitung;
    }

    public boolean isLolosPlayoffs(int peringkat) {
        int batasPlayoff = topLolosPlayoff > 0 ? topLolosPlayoff : 4;
        return peringkat > 0 && peringkat <= batasPlayoff;
    }

    @Override
    public String toString() {
        String tim = namaTim != null && !namaTim.isBlank() ? namaTim : "Tim #" + idTim;
        return tim + " (" + poin + " pts)";
    }
}
