package com.sipeka.client.model;

import com.google.gson.annotations.SerializedName;

import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * Entitas tabel pengaturan_turnamen (konfigurasi poin, BO, playoff, format turnamen, dan WebSocket).
 */
public class PengaturanTurnamen implements Identifiable {

    /** Mode struktur fase turnamen (OCP enum). */
    public enum FormatTurnamen {
        LIGA_ONLY(
                "Klasemen / Liga Saja",
                "Klasemen Saja",
                "Mode Klasemen Saja — tanpa bagan gugur, cocok untuk PUBG Mobile / Free Fire."),
        KNOCKOUT_ONLY(
                "Knockout Saja",
                "Knockout Saja",
                "Langsung gugur tanpa fase Liga — cocok untuk MLBB Knockout / eFootball."),
        LIGA_KNOCKOUT(
                "Klasemen + Knockout (Hybrid)",
                "Liga + KO",
                "Fase Klasemen Liga dilanjutkan bagan Playoffs — cocok untuk turnamen liga utama.");

        private final String displayLabel;
        private final String shortLabel;
        private final String description;

        FormatTurnamen(String displayLabel, String shortLabel, String description) {
            this.displayLabel = displayLabel;
            this.shortLabel = shortLabel;
            this.description = description;
        }

        public String displayLabel() {
            return displayLabel;
        }

        public String shortLabel() {
            return shortLabel;
        }

        public String description() {
            return description;
        }

        @Override
        public String toString() {
            return displayLabel;
        }

        public static FormatTurnamen fromCode(String raw) {
            if (raw == null || raw.isBlank()) {
                return null;
            }
            String norm = raw.trim().toUpperCase(Locale.ROOT);
            for (FormatTurnamen value : values()) {
                if (value.name().equals(norm)) {
                    return value;
                }
            }
            return null;
        }
    }

    /** Mode bagan eliminasi untuk babak Knockout (OCP enum). */
    public enum SistemEliminasi {
        SINGLE("Single Elimination (Kalah Gugur)", "SE", "Single Elimination"),
        DOUBLE("Double Elimination (Upper & Lower)", "DE", "Double Elimination");

        private final String displayLabel;
        private final String shortCode;
        private final String reportLabel;

        SistemEliminasi(String displayLabel, String shortCode, String reportLabel) {
            this.displayLabel = displayLabel;
            this.shortCode = shortCode;
            this.reportLabel = reportLabel;
        }

        public String displayLabel() {
            return displayLabel;
        }

        public String shortCode() {
            return shortCode;
        }

        public String reportLabel() {
            return reportLabel;
        }

        @Override
        public String toString() {
            return displayLabel;
        }

        public static SistemEliminasi fromCode(String raw) {
            if (raw == null || raw.isBlank()) {
                return null;
            }
            String norm = raw.trim().toUpperCase(Locale.ROOT);
            for (SistemEliminasi value : values()) {
                if (value.name().equals(norm) || value.shortCode.equals(norm)) {
                    return value;
                }
            }
            return null;
        }
    }

    /** Preset aturan standar per cabang game (OCP lookup table). */
    public record GamePreset(
            FormatTurnamen format,
            SistemEliminasi eliminasi,
            int poinMenang,
            int poinSeri,
            int poinKalah,
            int boLiga,
            int boPlayoff,
            int topLolosPlayoff) {
    }

    private static final GamePreset DEFAULT_PRESET = new GamePreset(
            FormatTurnamen.LIGA_KNOCKOUT, SistemEliminasi.DOUBLE, 3, 1, 0, 3, 5, 4);

    private static final Map<String, GamePreset> GAME_PRESETS = Map.of(
            "PUBGM", new GamePreset(FormatTurnamen.LIGA_ONLY, SistemEliminasi.SINGLE, 1, 0, 0, 1, 0, 0),
            "FF", new GamePreset(FormatTurnamen.LIGA_ONLY, SistemEliminasi.SINGLE, 1, 0, 0, 1, 0, 0),
            "EFB", new GamePreset(FormatTurnamen.KNOCKOUT_ONLY, SistemEliminasi.SINGLE, 0, 0, 0, 0, 3, 0),
            "MLBB", new GamePreset(FormatTurnamen.LIGA_KNOCKOUT, SistemEliminasi.DOUBLE, 3, 1, 0, 3, 5, 4),
            "VAL", new GamePreset(FormatTurnamen.LIGA_KNOCKOUT, SistemEliminasi.DOUBLE, 3, 1, 0, 3, 5, 4)
    );

    public static GamePreset presetForGame(String singkatanGame) {
        if (singkatanGame == null || singkatanGame.isBlank()) {
            return DEFAULT_PRESET;
        }
        return GAME_PRESETS.getOrDefault(singkatanGame.trim().toUpperCase(Locale.ROOT), DEFAULT_PRESET);
    }
    @SerializedName(value = "id_pengaturan", alternate = {"id"})
    private int id;

    @SerializedName(value = "id_game", alternate = {"id_cabang"})
    private int idGame;

    @SerializedName("nama_game")
    private String namaGame;

    @SerializedName(value = "singkatan_game", alternate = {"nama_cabang"})
    private String singkatanGame;

    @SerializedName("kode_game")
    private String kodeGame;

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

    @SerializedName(value = "top_lolos_playoff", alternate = {"top_playoff"})
    private int topLolosPlayoff;

    @SerializedName("ws_host")
    private String wsHost;

    @SerializedName("ws_port")
    private int wsPort;

    @SerializedName("format_turnamen")
    private String formatTurnamen;

    @SerializedName("sistem_eliminasi")
    private String sistemEliminasi;

    public PengaturanTurnamen() {
        // Dibutuhkan oleh Gson
    }

    public PengaturanTurnamen(int id, int idGame, String singkatanGame, String namaTurnamen,
                              int poinMenang, int poinSeri, int poinKalah, int boLiga,
                              int boPlayoff, int topLolosPlayoff, String wsHost, int wsPort) {
        this.id = id;
        this.idGame = idGame;
        this.singkatanGame = singkatanGame;
        this.kodeGame = singkatanGame;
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
        this.kodeGame = source.kodeGame;
        this.namaTurnamen = source.namaTurnamen;
        this.poinMenang = source.poinMenang;
        this.poinSeri = source.poinSeri;
        this.poinKalah = source.poinKalah;
        this.boLiga = source.boLiga;
        this.boPlayoff = source.boPlayoff;
        this.topLolosPlayoff = source.topLolosPlayoff;
        this.wsHost = source.wsHost;
        this.wsPort = source.wsPort;
        this.formatTurnamen = source.formatTurnamen;
        this.sistemEliminasi = source.sistemEliminasi;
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
        return singkatanGame != null && !singkatanGame.isBlank() ? singkatanGame : kodeGame;
    }

    public void setSingkatanGame(String singkatanGame) {
        this.singkatanGame = singkatanGame;
        if (this.kodeGame == null || this.kodeGame.isBlank()) {
            this.kodeGame = singkatanGame;
        }
    }

    public String getKodeGame() {
        return kodeGame != null && !kodeGame.isBlank() ? kodeGame : singkatanGame;
    }

    public void setKodeGame(String kodeGame) {
        this.kodeGame = kodeGame;
        if (this.singkatanGame == null || this.singkatanGame.isBlank()) {
            this.singkatanGame = kodeGame;
        }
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

    public String getFormatTurnamen() {
        return formatTurnamen;
    }

    public void setFormatTurnamen(String formatTurnamen) {
        this.formatTurnamen = formatTurnamen;
    }

    public String getSistemEliminasi() {
        return sistemEliminasi;
    }

    public void setSistemEliminasi(String sistemEliminasi) {
        this.sistemEliminasi = sistemEliminasi;
    }

    /** Menurunkan FormatTurnamen secara otomatis jika field JSON format_turnamen belum tersedia. */
    public FormatTurnamen resolveFormatTurnamen() {
        FormatTurnamen parsed = FormatTurnamen.fromCode(formatTurnamen);
        if (parsed != null) {
            return parsed;
        }
        if (boLiga > 0 && boPlayoff <= 0) {
            return FormatTurnamen.LIGA_ONLY;
        }
        if (boLiga <= 0 && boPlayoff > 0) {
            return FormatTurnamen.KNOCKOUT_ONLY;
        }
        return FormatTurnamen.LIGA_KNOCKOUT;
    }

    /** Menurunkan SistemEliminasi (default EFB -> SINGLE, lainnya -> DOUBLE). */
    public SistemEliminasi resolveSistemEliminasi() {
        SistemEliminasi parsed = SistemEliminasi.fromCode(sistemEliminasi);
        if (parsed != null) {
            return parsed;
        }
        if ("EFB".equalsIgnoreCase(singkatanGame)) {
            return SistemEliminasi.SINGLE;
        }
        return SistemEliminasi.DOUBLE;
    }

    public String formatPoinSummary() {
        if (resolveFormatTurnamen() == FormatTurnamen.KNOCKOUT_ONLY) {
            return "-";
        }
        return poinMenang + " / " + poinSeri + " / " + poinKalah;
    }

    public String formatTopPlayoffSummary() {
        if (resolveFormatTurnamen() == FormatTurnamen.LIGA_KNOCKOUT && topLolosPlayoff > 0) {
            return "Top " + topLolosPlayoff;
        }
        return "-";
    }

    public String formatBoSummary() {
        FormatTurnamen fmt = resolveFormatTurnamen();
        SistemEliminasi elim = resolveSistemEliminasi();
        return switch (fmt) {
            case LIGA_ONLY -> "Klasemen • BO" + Math.max(1, boLiga);
            case KNOCKOUT_ONLY -> "KO (" + elim.shortCode() + ") • BO" + Math.max(1, boPlayoff);
            case LIGA_KNOCKOUT -> "Liga BO" + Math.max(1, boLiga)
                    + " • KO BO" + Math.max(1, boPlayoff) + " (" + elim.shortCode() + ")";
        };
    }

    public String formatReportDescription() {
        FormatTurnamen fmt = resolveFormatTurnamen();
        SistemEliminasi elim = resolveSistemEliminasi();
        return switch (fmt) {
            case LIGA_ONLY -> "Klasemen Saja (BO" + Math.max(1, boLiga) + ")";
            case KNOCKOUT_ONLY -> "Knockout Saja (" + elim.shortCode() + " • BO" + Math.max(1, boPlayoff) + ")";
            case LIGA_KNOCKOUT -> "Liga + KO (" + elim.shortCode() + " • BO"
                    + Math.max(1, boLiga) + "/BO" + Math.max(1, boPlayoff) + ")";
        };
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
