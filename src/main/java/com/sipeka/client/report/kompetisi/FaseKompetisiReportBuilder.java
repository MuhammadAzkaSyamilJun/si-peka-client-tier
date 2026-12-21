package com.sipeka.client.report.kompetisi;

import com.sipeka.client.model.FaseKompetisi;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * SRP / OCP / LSP: membangun {@link ReportDocument} Laporan Struktur &amp; Progres Fase Kompetisi.
 */
public final class FaseKompetisiReportBuilder implements ReportDocumentBuilder<FaseKompetisiReportBuilder.Input> {

    private static final DateTimeFormatter PRINT_TIME_FMT = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm");

    @Override
    public ReportDocument build(Input source) {
        List<FaseKompetisi> faseList = source != null && source.faseList() != null
                ? source.faseList() : List.of();
        String printedBy = nonBlank(source != null ? source.printedBy() : null, "Panitia SI-PEKA");
        String role = nonBlank(source != null ? source.userRole() : null, "Admin");

        int selesai = 0;
        int berlangsung = 0;
        int belumMulai = 0;
        List<List<String>> rows = new ArrayList<>(faseList.size());

        int no = 1;
        for (FaseKompetisi f : faseList) {
            if (f == null) {
                continue;
            }
            String status = nonBlank(f.getStatus(), "-").toUpperCase(Locale.ROOT);
            if ("SELESAI".equals(status)) {
                selesai++;
            } else if ("BERLANGSUNG".equals(status) || "LIVE".equals(status)) {
                berlangsung++;
            } else {
                belumMulai++;
            }

            rows.add(List.of(
                    String.valueOf(no++),
                    String.valueOf(f.getId()),
                    nonBlank(f.getNamaTurnamen(), "-"),
                    nonBlank(f.getNamaFase(), "-"),
                    nonBlank(f.getTipeFase(), "-"),
                    String.valueOf(f.getUrutan()),
                    status
            ));
        }

        List<ReportDocument.MetadataItem> metadata = List.of(
                new ReportDocument.MetadataItem("Dicetak Oleh", printedBy),
                new ReportDocument.MetadataItem("Role", role),
                new ReportDocument.MetadataItem("Waktu Cetak", LocalDateTime.now().format(PRINT_TIME_FMT)),
                new ReportDocument.MetadataItem("Filter Aktif", "Semua Fase Kompetisi")
        );

        List<ReportDocument.SummaryItem> summaries = List.of(
                new ReportDocument.SummaryItem("Total Fase", String.valueOf(rows.size())),
                new ReportDocument.SummaryItem("Selesai", String.valueOf(selesai)),
                new ReportDocument.SummaryItem("Berlangsung", String.valueOf(berlangsung)),
                new ReportDocument.SummaryItem("Belum Mulai", String.valueOf(belumMulai))
        );

        List<String> headers = List.of("No", "ID", "Turnamen", "Nama Fase", "Tipe Fase", "Urutan", "Status");
        List<Double> weights = List.of(0.50, 0.55, 2.30, 2.30, 1.10, 0.65, 1.20);

        return new ReportDocument(
                "LAPORAN STRUKTUR & PROGRES FASE KOMPETISI",
                "Daftar Fase Regular Season Liga & Babak Playoffs (SI-PEKA)",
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
            List<FaseKompetisi> faseList,
            String printedBy,
            String userRole) {
    }
}
