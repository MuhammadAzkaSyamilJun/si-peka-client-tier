package com.sipeka.client.model;

import com.google.gson.annotations.SerializedName;

import java.util.Collections;
import java.util.List;

/**
 * Model respons JSON untuk GET /api/report/kompetisi (selaras dengan ReportService.php).
 * Mendukung struktur ringkasan + turnamen + per_cabang_game serta opsional klasemen + pertandingan.
 */
public class KompetisiReport {
    @SerializedName("ringkasan")
    private Ringkasan ringkasan;

    @SerializedName("turnamen")
    private List<TurnamenStat> turnamen;

    @SerializedName("per_cabang_game")
    private List<CabangGameStat> perCabangGame;

    @SerializedName("klasemen")
    private List<KlasemenEntry> klasemen;

    @SerializedName("pertandingan")
    private List<PertandinganEntry> pertandingan;

    public Ringkasan getRingkasan() {
        return ringkasan;
    }

    public List<TurnamenStat> getTurnamen() {
        return turnamen != null ? turnamen : Collections.emptyList();
    }

    public List<CabangGameStat> getPerCabangGame() {
        return perCabangGame != null ? perCabangGame : Collections.emptyList();
    }

    public List<KlasemenEntry> getKlasemen() {
        return klasemen != null ? klasemen : Collections.emptyList();
    }

    public List<PertandinganEntry> getPertandingan() {
        return pertandingan != null ? pertandingan : Collections.emptyList();
    }

    public static class Ringkasan {
        @SerializedName("total_cabang_game")
        private int totalCabangGame;

        @SerializedName("total_turnamen")
        private int totalTurnamen;

        @SerializedName("total_fase")
        private int totalFase;

        @SerializedName("total_tim")
        private int totalTim;

        @SerializedName("tim_lunas")
        private int timLunas;

        @SerializedName("tim_belum_lunas")
        private int timBelumLunas;

        @SerializedName("total_pemain")
        private int totalPemain;

        @SerializedName("total_pertandingan")
        private int totalPertandingan;

        @SerializedName("pertandingan_selesai")
        private int pertandinganSelesai;

        @SerializedName("pertandingan_live")
        private int pertandinganLive;

        @SerializedName("pertandingan_terjadwal")
        private int pertandinganTerjadwal;

        public int getTotalCabangGame() { return totalCabangGame; }
        public int getTotalTurnamen() { return totalTurnamen; }
        public int getTotalFase() { return totalFase; }
        public int getTotalTim() { return totalTim; }
        public int getTimLunas() { return timLunas; }
        public int getTimBelumLunas() { return timBelumLunas; }
        public int getTotalPemain() { return totalPemain; }
        public int getTotalPertandingan() { return totalPertandingan; }
        public int getPertandinganSelesai() { return pertandinganSelesai; }
        public int getPertandinganLive() { return pertandinganLive; }
        public int getPertandinganTerjadwal() { return pertandinganTerjadwal; }
    }

    public static class TurnamenStat {
        @SerializedName("id")
        private int id;

        @SerializedName("id_game")
        private int idGame;

        @SerializedName("nama_turnamen")
        private String namaTurnamen;

        @SerializedName("nama_game")
        private String namaGame;

        @SerializedName("singkatan_game")
        private String singkatanGame;

        @SerializedName("total_fase")
        private int totalFase;

        @SerializedName("total_pertandingan")
        private int totalPertandingan;

        @SerializedName("pertandingan_selesai")
        private int pertandinganSelesai;

        @SerializedName("pertandingan_live")
        private int pertandinganLive;

        @SerializedName("pertandingan_terjadwal")
        private int pertandinganTerjadwal;

        public int getId() { return id; }
        public int getIdGame() { return idGame; }
        public String getNamaTurnamen() { return namaTurnamen != null ? namaTurnamen : ""; }
        public String getNamaGame() { return namaGame != null ? namaGame : ""; }
        public String getSingkatanGame() { return singkatanGame != null ? singkatanGame : ""; }
        public int getTotalFase() { return totalFase; }
        public int getTotalPertandingan() { return totalPertandingan; }
        public int getPertandinganSelesai() { return pertandinganSelesai; }
        public int getPertandinganLive() { return pertandinganLive; }
        public int getPertandinganTerjadwal() { return pertandinganTerjadwal; }
    }

    public static class CabangGameStat {
        @SerializedName("id")
        private int id;

        @SerializedName("nama_game")
        private String namaGame;

        @SerializedName("singkatan")
        private String singkatan;

        @SerializedName("biaya_registrasi")
        private double biayaRegistrasi;

        @SerializedName("total_tim")
        private int totalTim;

        @SerializedName("tim_lunas")
        private int timLunas;

        @SerializedName("tim_belum_lunas")
        private int timBelumLunas;

        @SerializedName("total_pemain")
        private int totalPemain;

        public int getId() { return id; }
        public String getNamaGame() { return namaGame != null ? namaGame : ""; }
        public String getSingkatan() { return singkatan != null ? singkatan : ""; }
        public double getBiayaRegistrasi() { return biayaRegistrasi; }
        public int getTotalTim() { return totalTim; }
        public int getTimLunas() { return timLunas; }
        public int getTimBelumLunas() { return timBelumLunas; }
        public int getTotalPemain() { return totalPemain; }
    }

    public static class KlasemenEntry {
        @SerializedName("nama_turnamen")
        private String namaTurnamen;

        @SerializedName("top_lolos_playoff")
        private int topLolosPlayoff;

        @SerializedName("nama_tim")
        private String namaTim;

        @SerializedName("singkatan_tim")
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

        public String getNamaTurnamen() { return namaTurnamen != null ? namaTurnamen : ""; }
        public int getTopLolosPlayoff() { return topLolosPlayoff; }
        public String getNamaTim() { return namaTim != null ? namaTim : ""; }
        public String getSingkatanTim() { return singkatanTim != null ? singkatanTim : ""; }
        public int getMain() { return main; }
        public int getMenang() { return menang; }
        public int getKalah() { return kalah; }
        public int getGameWin() { return gameWin; }
        public int getGameLose() { return gameLose; }
        public int getNetGameWin() { return netGameWin; }
        public int getPoin() { return poin; }
    }

    public static class PertandinganEntry {
        @SerializedName("nama_turnamen")
        private String namaTurnamen;

        @SerializedName("skor_a")
        private int skorA;

        @SerializedName("skor_b")
        private int skorB;

        public String getNamaTurnamen() { return namaTurnamen != null ? namaTurnamen : ""; }
        public int getSkorA() { return skorA; }
        public int getSkorB() { return skorB; }
    }
}
