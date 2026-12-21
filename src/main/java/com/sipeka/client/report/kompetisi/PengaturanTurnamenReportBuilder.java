package com.sipeka.client.report.kompetisi;

import com.sipeka.client.model.PengaturanTurnamen;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * SRP / OCP / LSP: membangun {@link ReportDocument} Laporan Rekap &amp; Konfigurasi Turnamen.
 */
public final class PengaturanTurnamenReportBuilder implements ReportDocumentBuilder<PengaturanTurnamenReportBuilder.Input> {

    private static final DateTimeFormatter PRINT_TIME_FMT = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm");

    @Override
    public ReportDocument build(Input source) {
        List<PengaturanTurnamen> entries = source != null && source.entries() != null
                ? source.entries() : List.of();
        String printedBy = nonBlank(source != null ? source.printedBy() : null, "Panitia SI-PEKA");
        String role = nonBlank(source != null ? source.userRole() : null, "Admin");
        String filterInfo = nonBlank(source != null ? source.filterInfo() : null, "Semua Turnamen Aktif");

        Set<String> uniqueGames = new LinkedHashSet<>();
        Set<String> uniqueWsHosts = new LinkedHashSet<>();
        int ligaOnlyCount = 0;
        int knockoutOnlyCount = 0;
        int hybridCount = 0;
        List<List<String>> rows = new ArrayList<>(entries.size());

        int no = 1;
        for (PengaturanTurnamen p : entries) {
            if (p == null) {
                continue;
            }
            switch (p.resolveFormatTurnamen()) {
                case LIGA_ONLY -> ligaOnlyCount++;
                case KNOCKOUT_ONLY -> knockoutOnlyCount++;
                case LIGA_KNOCKOUT -> hybridCount++;
            }
            String game = nonBlank(p.getSingkatanGame(), nonBlank(p.getNamaGame(), "-"));
            if (!"-".equals(game)) {
                uniqueGames.add(game);
            }
            String wsEndpoint = nonBlank(p.getWsHost(), "127.0.0.1") + ":" + p.getWsPort();
            uniqueWsHosts.add(wsEndpoint);

            rows.add(List.of(
                    String.valueOf(no++),
                    game,
                    nonBlank(p.getNamaTurnamen(), "-"),
                    p.formatReportDescription(),
                    p.formatPoinSummary(),
                    p.formatTopPlayoffSummary(),
                    wsEndpoint
            ));
        }

        List<ReportDocument.MetadataItem> metadata = List.of(
                new ReportDocument.MetadataItem("Dicetak Oleh", printedBy),
                new ReportDocument.MetadataItem("Role", role),
                new ReportDocument.MetadataItem("Waktu Cetak", LocalDateTime.now().format(PRINT_TIME_FMT)),
                new ReportDocument.MetadataItem("Filter Aktif", filterInfo)
        );

        List<ReportDocument.SummaryItem> summaries = List.of(
                new ReportDocument.SummaryItem("Total Turnamen", String.valueOf(rows.size())),
                new ReportDocument.SummaryItem("Liga / KO / Hybrid",
                        ligaOnlyCount + " / " + knockoutOnlyCount + " / " + hybridCount),
                new ReportDocument.SummaryItem("Cabang Game", String.valueOf(uniqueGames.size())),
                new ReportDocument.SummaryItem("Endpoint WebSocket", String.valueOf(uniqueWsHosts.size()))
        );

        List<String> headers = List.of(
                "No", "Game", "Nama Turnamen", "Format Turnamen", "Poin (M/S/K)", "Top Playoff", "Server WebSocket"
        );
        List<Double> weights = List.of(0.50, 0.80, 2.45, 2.15, 1.05, 0.90, 1.45);

        return new ReportDocument(
                "LAPORAN REKAP & KONFIGURASI TURNAMEN",
                "Modul Pengaturan Turnamen & Server WebSocket (SI-PEKA)",
                metadata,
                summaries,
                headers,
                weights,
                rows
        );
    }

    private static String nonBlank(String value, String fallback) {
        return value != null && !value.isBlank() ? value.trim() : fallback;
    }

    public record Input(
            List<PengaturanTurnamen> entries,
            String printedBy,
            String userRole,
            String filterInfo) {
    }
}
