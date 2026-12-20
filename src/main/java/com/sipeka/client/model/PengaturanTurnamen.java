package com.sipeka.client.model;

import com.google.gson.annotations.SerializedName;

import java.util.Objects;

/**
 * Entitas tabel pengaturan_turnamen (konfigurasi poin, BO, playoff, dan WebSocket).
 */
public class PengaturanTurnamen implements Identifiable {
    @SerializedName(value = "id_pengaturan", alternate = {"id"})
    private int id;

    @SerializedName(value = "id_game", alternate = {"id_cabang"})
    private int idGame;

    @SerializedName("nama_game")
    private String namaGame;

    @SerializedName(value = "singkatan_game", alternate = {"nama_cabang"})
    private String singkatanGame;

    @SerializedName("nama_turnamen")
    private String namaTurnamen;

    @SerializedName("poin_menang")
    private int poinMenang;

    @SerializedName("poin_seri")
    private int poinSeri;

    @SerializedName("poin_kalah")
    private int poinKalah;

    @SerializedName("bo_liga")
    private int boLiga;

    @SerializedName("bo_playoff")
    private int boPlayoff;

    @SerializedName("top_lolos_playoff")
    private int topLolosPlayoff;

    @SerializedName("ws_host")
    private String wsHost;

    @SerializedName("ws_port")
    private int wsPort;

    public PengaturanTurnamen() {
        // Dibutuhkan oleh Gson
    }

    public PengaturanTurnamen(int id, int idGame, String singkatanGame, String namaTurnamen,
                              int poinMenang, int poinSeri, int poinKalah, int boLiga,
                              int boPlayoff, int topLolosPlayoff, String wsHost, int wsPort) {
        this.id = id;
        this.idGame = idGame;
        this.singkatanGame = singkatanGame;
        this.namaTurnamen = namaTurnamen;
        this.poinMenang = poinMenang;
        this.poinSeri = poinSeri;
        this.poinKalah = poinKalah;
        this.boLiga = boLiga;
        this.boPlayoff = boPlayoff;
        this.topLolosPlayoff = topLolosPlayoff;
        this.wsHost = wsHost;
        this.wsPort = wsPort;
    }

    public PengaturanTurnamen(PengaturanTurnamen source) {
        Objects.requireNonNull(source, "source");
        this.id = source.id;
        this.idGame = source.idGame;
        this.namaGame = source.namaGame;
        this.singkatanGame = source.singkatanGame;
        this.namaTurnamen = source.namaTurnamen;
        this.poinMenang = source.poinMenang;
        this.poinSeri = source.poinSeri;
        this.poinKalah = source.poinKalah;
        this.boLiga = source.boLiga;
        this.boPlayoff = source.boPlayoff;
        this.topLolosPlayoff = source.topLolosPlayoff;
        this.wsHost = source.wsHost;
        this.wsPort = source.wsPort;
    }

    @Override
    public int getId() {
        return id;
    }

    @Override
    public void setId(int id) {
        this.id = id;
    }

    public int getIdGame() {
        return idGame;
    }

    public void setIdGame(int idGame) {
        this.idGame = idGame;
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

    public String getNamaTurnamen() {
        return namaTurnamen;
    }

    public void setNamaTurnamen(String namaTurnamen) {
        this.namaTurnamen = namaTurnamen;
    }

    public int getPoinMenang() {
        return poinMenang;
    }

    public void setPoinMenang(int poinMenang) {
        this.poinMenang = poinMenang;
    }

    public int getPoinSeri() {
        return poinSeri;
    }

    public void setPoinSeri(int poinSeri) {
        this.poinSeri = poinSeri;
    }

    public int getPoinKalah() {
        return poinKalah;
    }

    public void setPoinKalah(int poinKalah) {
        this.poinKalah = poinKalah;
    }

    public int getBoLiga() {
        return boLiga;
    }

    public void setBoLiga(int boLiga) {
        this.boLiga = boLiga;
    }

    public int getBoPlayoff() {
        return boPlayoff;
    }

    public void setBoPlayoff(int boPlayoff) {
        this.boPlayoff = boPlayoff;
    }

    public int getTopLolosPlayoff() {
        return topLolosPlayoff;
    }

    public void setTopLolosPlayoff(int topLolosPlayoff) {
        this.topLolosPlayoff = topLolosPlayoff;
    }

    public String getWsHost() {
        return wsHost;
    }

    public void setWsHost(String wsHost) {
        this.wsHost = wsHost;
    }

    public int getWsPort() {
        return wsPort;
    }

    public void setWsPort(int wsPort) {
        this.wsPort = wsPort;
    }

    @Override
    public String toString() {
        if (namaTurnamen != null && !namaTurnamen.isBlank()) {
            return singkatanGame != null && !singkatanGame.isBlank()
                    ? "[" + singkatanGame + "] " + namaTurnamen
                    : namaTurnamen;
        }
        return "Pengaturan #" + id;
    }
}
