package com.sipeka.client.model;

import com.google.gson.annotations.SerializedName;

import java.util.Objects;

/**
 * Entitas tabel pertandingan (jadwal, skor, dan status pertandingan).
 */
public class Pertandingan implements Identifiable {
    public static final String STATUS_TERJADWAL = "TERJADWAL";
    public static final String STATUS_LIVE = "LIVE";
    public static final String STATUS_SELESAI = "SELESAI";

    @SerializedName(value = "id_pertandingan", alternate = {"id"})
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

    @SerializedName("kode_match")
    private String kodeMatch;

    @SerializedName("babak")
    private String babak;

    @SerializedName("tanggal")
    private String tanggal;

    @SerializedName("waktu")
    private String waktu;

    @SerializedName("id_tim_a")
    private int idTimA;

    @SerializedName("nama_tim_a")
    private String namaTimA;

    @SerializedName("singkatan_tim_a")
    private String singkatanTimA;

    @SerializedName("id_tim_b")
    private int idTimB;

    @SerializedName("nama_tim_b")
    private String namaTimB;

    @SerializedName("singkatan_tim_b")
    private String singkatanTimB;

    @SerializedName("skor_a")
    private int skorA;

    @SerializedName("skor_b")
    private int skorB;

    @SerializedName("best_of")
    private int bestOf;

    @SerializedName("status_match")
    private String statusMatch;

    @SerializedName("id_pemenang")
    private Integer idPemenang;

    @SerializedName("nama_pemenang")
    private String namaPemenang;

    public Pertandingan() {
        // Dibutuhkan oleh Gson
    }

    public Pertandingan(int id, int idFase, String kodeMatch, String namaFase, String babak,
                        String tanggal, String waktu, int idTimA, String namaTimA, int idTimB, String namaTimB,
                        int skorA, int skorB, int bestOf, String statusMatch, String namaPemenang) {
        this.id = id;
        this.idFase = idFase;
        this.kodeMatch = kodeMatch;
        this.namaFase = namaFase;
        this.babak = babak;
        this.tanggal = tanggal;
        this.waktu = waktu;
        this.idTimA = idTimA;
        this.namaTimA = namaTimA;
        this.idTimB = idTimB;
        this.namaTimB = namaTimB;
        this.skorA = skorA;
        this.skorB = skorB;
        this.bestOf = bestOf;
        this.statusMatch = statusMatch;
        this.namaPemenang = namaPemenang;
    }

    public Pertandingan(Pertandingan source) {
        Objects.requireNonNull(source, "source");
        this.id = source.id;
        this.idFase = source.idFase;
        this.namaFase = source.namaFase;
        this.tipeFase = source.tipeFase;
        this.idTurnamen = source.idTurnamen;
        this.namaTurnamen = source.namaTurnamen;
        this.kodeMatch = source.kodeMatch;
        this.babak = source.babak;
        this.tanggal = source.tanggal;
        this.waktu = source.waktu;
        this.idTimA = source.idTimA;
        this.namaTimA = source.namaTimA;
        this.singkatanTimA = source.singkatanTimA;
        this.idTimB = source.idTimB;
        this.namaTimB = source.namaTimB;
        this.singkatanTimB = source.singkatanTimB;
        this.skorA = source.skorA;
        this.skorB = source.skorB;
        this.bestOf = source.bestOf;
        this.statusMatch = source.statusMatch;
        this.idPemenang = source.idPemenang;
        this.namaPemenang = source.namaPemenang;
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

    public String getKodeMatch() {
        return kodeMatch;
    }

    public void setKodeMatch(String kodeMatch) {
        this.kodeMatch = kodeMatch;
    }

    public String getBabak() {
        return babak;
    }

    public void setBabak(String babak) {
        this.babak = babak;
    }

    public String getTanggal() {
        return tanggal;
    }

    public void setTanggal(String tanggal) {
        this.tanggal = tanggal;
    }

    public String getWaktu() {
        return waktu;
    }

    public void setWaktu(String waktu) {
        this.waktu = waktu;
    }

    public int getIdTimA() {
        return idTimA;
    }

    public void setIdTimA(int idTimA) {
        this.idTimA = idTimA;
    }

    public String getNamaTimA() {
        return namaTimA;
    }

    public void setNamaTimA(String namaTimA) {
        this.namaTimA = namaTimA;
    }

    public String getSingkatanTimA() {
        return singkatanTimA;
    }

    public void setSingkatanTimA(String singkatanTimA) {
        this.singkatanTimA = singkatanTimA;
    }

    public int getIdTimB() {
        return idTimB;
    }

    public void setIdTimB(int idTimB) {
        this.idTimB = idTimB;
    }

    public String getNamaTimB() {
        return namaTimB;
    }

    public void setNamaTimB(String namaTimB) {
        this.namaTimB = namaTimB;
    }

    public String getSingkatanTimB() {
        return singkatanTimB;
    }

    public void setSingkatanTimB(String singkatanTimB) {
        this.singkatanTimB = singkatanTimB;
    }

    public int getSkorA() {
        return skorA;
    }

    public void setSkorA(int skorA) {
        this.skorA = skorA;
    }

    public int getSkorB() {
        return skorB;
    }

    public void setSkorB(int skorB) {
        this.skorB = skorB;
    }

    public int getBestOf() {
        return bestOf;
    }

    public void setBestOf(int bestOf) {
        this.bestOf = bestOf;
    }

    public String getStatusMatch() {
        return statusMatch;
    }

    public void setStatusMatch(String statusMatch) {
        this.statusMatch = statusMatch;
    }

    public Integer getIdPemenang() {
        return idPemenang;
    }

    public void setIdPemenang(Integer idPemenang) {
        this.idPemenang = idPemenang;
    }

    public String getNamaPemenang() {
        return namaPemenang;
    }

    public void setNamaPemenang(String namaPemenang) {
        this.namaPemenang = namaPemenang;
    }

    public boolean isSelesai() {
        return STATUS_SELESAI.equalsIgnoreCase(statusMatch);
    }

    public boolean isLive() {
        return STATUS_LIVE.equalsIgnoreCase(statusMatch);
    }

    public boolean isTimAMenang() {
        return isSelesai() && skorA > skorB;
    }

    public boolean isTimBMenang() {
        return isSelesai() && skorB > skorA;
    }

    @Override
    public String toString() {
        String timA = namaTimA != null && !namaTimA.isBlank() ? namaTimA : "TBD";
        String timB = namaTimB != null && !namaTimB.isBlank() ? namaTimB : "TBD";
        return kodeMatch != null && !kodeMatch.isBlank()
                ? kodeMatch + ": " + timA + " vs " + timB
                : timA + " vs " + timB;
    }
}
