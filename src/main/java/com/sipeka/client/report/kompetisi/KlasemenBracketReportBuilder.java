package com.sipeka.client.report.kompetisi;

import com.sipeka.client.model.PengaturanTurnamen;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * SRP / OCP / LSP: membangun {@link ReportDocument} Laporan Klasemen &amp; Bagan Knockout
 * menyesuaikan format turnamen ({@code LIGA_ONLY}, {@code KNOCKOUT_ONLY}, {@code LIGA_KNOCKOUT})
 * serta sistem eliminasi ({@code SINGLE} / {@code DOUBLE}).
 */
public final class KlasemenBracketReportBuilder implements ReportDocumentBuilder<KlasemenBracketReportBuilder.Input> {

    private static final DateTimeFormatter PRINT_TIME_FMT = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm");

    @Override
    public ReportDocument build(Input source) {
        List<StandingEntry> standings = source != null && source.standings() != null
                ? source.standings() : List.of();
        List<BracketSlotEntry> bracketSlots = source != null && source.bracketSlots() != null
                ? source.bracketSlots() : List.of();
        String turnamen = nonBlank(source != null ? source.activeTournament() : null, "Semua Turnamen");
        String keyword = source != null && source.searchKeyword() != null ? source.searchKeyword().trim() : "";
        String printedBy = nonBlank(source != null ? source.printedBy() : null, "Panitia SI-PEKA");
        String role = nonBlank(source != null ? source.userRole() : null, "Admin");
        PengaturanTurnamen.FormatTurnamen format = source != null && source.formatTurnamen() != null
                ? source.formatTurnamen() : PengaturanTurnamen.FormatTurnamen.LIGA_KNOCKOUT;
        boolean singleElimination = source != null && source.singleElimination();

        int lolosCount = 0;
        List<List<String>> standingRows = new ArrayList<>(standings.size());
        for (StandingEntry s : standings) {
            if (s == null) {
                continue;
            }
            if (s.lolosPlayoff()) {
                lolosCount++;
            }
            String net = (s.netGameWin() > 0 ? "+" : "") + s.netGameWin();
            standingRows.add(List.of(
                    s.rank() + ".",
                    nonBlank(s.teamName(), "-"),
                    String.valueOf(s.main()),
                    String.valueOf(s.menang()),
                    String.valueOf(s.seri()),
                    String.valueOf(s.kalah()),
                    String.valueOf(s.poin()),
                    net + " (" + s.gameWin() + "-" + s.gameLose() + ")",
                    nonBlank(s.keterangan(), "-")
            ));
        }

        List<List<String>> bracketRows = new ArrayList<>(bracketSlots.size());
        for (BracketSlotEntry b : bracketSlots) {
            if (b == null) {
                continue;
            }
            if (singleElimination && b.slotName() != null
                    && b.slotName().toUpperCase(Locale.ROOT).startsWith("LB-")) {
                continue;
            }
            String skor = b.scoreTextA() + " - " + b.scoreTextB();
            bracketRows.add(List.of(
                    nonBlank(b.slotName(), "-"),
                    nonBlank(b.label(), "-"),
                    nonBlank(b.timeLabel(), "TBD"),
                    "BO" + (b.bestOf() > 0 ? b.bestOf() : 5),
                    nonBlank(b.teamA(), "TBD"),
                    skor,
                    nonBlank(b.teamB(), "TBD"),
                    nonBlank(b.status(), "TERJADWAL")
            ));
        }

        String filterDesc = keyword.isEmpty()
                ? turnamen
                : turnamen + " | Kata kunci: \"" + keyword + "\"";
        String formatLabel = switch (format) {
            case LIGA_ONLY -> "Klasemen Saja (Tanpa Babak Knockout)";
            case KNOCKOUT_ONLY -> "Knockout Saja (" + (singleElimination ? "Single Elimination" : "Double Elimination") + ")";
            case LIGA_KNOCKOUT -> "Liga + Knockout (" + (singleElimination ? "Single Elimination" : "Double Elimination") + ")";
        };

        List<ReportDocument.MetadataItem> metadata = List.of(
                new ReportDocument.MetadataItem("Dicetak Oleh", printedBy),
                new ReportDocument.MetadataItem("Role", role),
                new ReportDocument.MetadataItem("Waktu Cetak", LocalDateTime.now().format(PRINT_TIME_FMT)),
                new ReportDocument.MetadataItem("Filter Aktif", filterDesc),
                new ReportDocument.MetadataItem("Format Turnamen", formatLabel)
        );

        ReportDocument.TableSection standingSection = new ReportDocument.TableSection(
                "Klasemen Regular Season (" + turnamen + ")",
                List.of("Pos", "Tim", "Main", "Menang", "Seri", "Kalah", "Poin", "Game W-L (Net)", "Keterangan"),
                List.of(0.55, 2.20, 0.65, 0.75, 0.65, 0.70, 0.70, 1.35, 1.45),
                standingRows
        );

        String bracketSuffix = singleElimination
                ? " - Knockout Bracket (Single Elimination)"
                : " - Ringkasan Upper & Lower Bracket";
        String bracketTitle = nonBlank(source != null ? source.bracketSubtitle() : null, "Playoffs Bracket")
                + bracketSuffix;
        ReportDocument.TableSection bracketSection = new ReportDocument.TableSection(
                bracketTitle,
                List.of("Slot", "Kode Match", "Jam", "Format", "Tim A", "Skor", "Tim B", "Status"),
                List.of(0.85, 1.00, 0.65, 0.70, 1.85, 0.75, 1.85, 1.05),
                bracketRows
        );

        if (format == PengaturanTurnamen.FormatTurnamen.LIGA_ONLY) {
            List<ReportDocument.SummaryItem> summaries = List.of(
                    new ReportDocument.SummaryItem("Tim Ditampilkan", String.valueOf(standingRows.size())),
                    new ReportDocument.SummaryItem("Format Turnamen", "Klasemen Saja"),
                    new ReportDocument.SummaryItem("Slot Bracket", "- (Tanpa Knockout)")
            );
            return new ReportDocument(
                    "LAPORAN KLASEMEN LIGA",
                    "Catatan Format: Klasemen Saja — turnamen ini tidak memiliki babak Knockout (SI-PEKA)",
                    metadata,
                    summaries,
                    standingSection,
                    List.of()
            );
        }

        if (format == PengaturanTurnamen.FormatTurnamen.KNOCKOUT_ONLY) {
            String elimShort = singleElimination ? "Single Elimination" : "Double Elimination";
            List<ReportDocument.SummaryItem> summaries = List.of(
                    new ReportDocument.SummaryItem("Format Turnamen", "Knockout Saja"),
                    new ReportDocument.SummaryItem("Sistem Eliminasi", elimShort),
                    new ReportDocument.SummaryItem("Slot Bracket", String.valueOf(bracketRows.size()))
            );
            return new ReportDocument(
                    "LAPORAN BAGAN KNOCKOUT",
                    "Bagan Gugur Resmi — Format Knockout Saja (" + elimShort + ") (SI-PEKA)",
                    metadata,
                    summaries,
                    bracketSection,
                    List.of()
            );
        }

        List<ReportDocument.SummaryItem> summaries = List.of(
                new ReportDocument.SummaryItem("Tim Ditampilkan", String.valueOf(standingRows.size())),
                new ReportDocument.SummaryItem("Lolos Playoffs", String.valueOf(lolosCount)),
                new ReportDocument.SummaryItem("Slot Bracket", String.valueOf(bracketRows.size()))
        );
        return new ReportDocument(
                "LAPORAN KLASEMEN & BAGAN PLAYOFFS",
                "Peringkat Liga & Progres Bagan Knockout (SI-PEKA)",
                metadata,
                summaries,
                standingSection,
                List.of(bracketSection)
        );
    }

    private static String nonBlank(String value, String fallback) {
        return value != null && !value.isBlank() ? value.trim() : fallback;
    }

    public record StandingEntry(
            int rank,
            String teamName,
            int main,
            int menang,
            int seri,
            int kalah,
            int poin,
            int netGameWin,
            int gameWin,
            int gameLose,
            String keterangan,
            boolean lolosPlayoff) {
    }

    public record BracketSlotEntry(
            String slotName,
            String label,
            String timeLabel,
            int bestOf,
            String teamA,
            String teamB,
            String scoreTextA,
            String scoreTextB,
            String status) {
    }

    public record Input(
            List<StandingEntry> standings,
            List<BracketSlotEntry> bracketSlots,
            String bracketSubtitle,
            String activeTournament,
            String searchKeyword,
            String printedBy,
            String userRole,
            PengaturanTurnamen.FormatTurnamen formatTurnamen,
            boolean singleElimination) {
        public Input(
                List<StandingEntry> standings,
                List<BracketSlotEntry> bracketSlots,
                String bracketSubtitle,
                String activeTournament,
                String searchKeyword,
                String printedBy,
                String userRole) {
            this(standings, bracketSlots, bracketSubtitle, activeTournament, searchKeyword,
                    printedBy, userRole, PengaturanTurnamen.FormatTurnamen.LIGA_KNOCKOUT, false);
        }
    }
}
