package com.sipeka.client.report.kompetisi;

import com.sipeka.client.model.Pertandingan;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * SRP / OCP / LSP: membangun {@link ReportDocument} Laporan Resmi Jadwal &amp; Hasil Pertandingan
 * berdasarkan daftar pertandingan yang sedang tampil sesuai filter status aktif.
 */
public final class PertandinganReportBuilder implements ReportDocumentBuilder<PertandinganReportBuilder.Input> {

    private static final DateTimeFormatter PRINT_TIME_FMT = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm");
    private static final String[] BULAN_ID = {
            "Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agu", "Sep", "Okt", "Nov", "Des"
    };

    @Override
    public ReportDocument build(Input source) {
        List<Pertandingan> matches = source != null && source.matches() != null
                ? source.matches() : List.of();
        String statusFilter = nonBlank(source != null ? source.activeStatusFilter() : null, "SEMUA");
        String printedBy = nonBlank(source != null ? source.printedBy() : null, "Panitia SI-PEKA");
        String role = nonBlank(source != null ? source.userRole() : null, "Admin");

        int selesai = 0;
        int live = 0;
        int terjadwal = 0;
        List<List<String>> rows = new ArrayList<>(matches.size());

        int no = 1;
        for (Pertandingan m : matches) {
            if (m == null) {
                continue;
            }
            String status = nonBlank(m.getStatusMatch(), Pertandingan.STATUS_TERJADWAL).toUpperCase(Locale.ROOT);
            if (Pertandingan.STATUS_SELESAI.equals(status)) {
                selesai++;
            } else if (Pertandingan.STATUS_LIVE.equals(status)) {
                live++;
            } else {
                terjadwal++;
            }

            int bo = m.getBestOf() > 0 ? m.getBestOf() : 3;
            String skor = Pertandingan.STATUS_TERJADWAL.equals(status)
                    ? "vs"
                    : m.getSkorA() + " - " + m.getSkorB();
            String winner = resolveWinnerText(m);

            rows.add(List.of(
                    String.valueOf(no++),
                    nonBlank(m.getKodeMatch(), "-"),
                    nonBlank(m.getBabak(), nonBlank(m.getNamaFase(), "-")),
                    formatJadwal(m.getTanggal(), m.getWaktu()),
                    nonBlank(m.getNamaTimA(), "TBD"),
                    skor,
                    nonBlank(m.getNamaTimB(), "TBD"),
                    winner,
                    status + " (BO" + bo + ")"
            ));
        }

        List<ReportDocument.MetadataItem> metadata = List.of(
                new ReportDocument.MetadataItem("Dicetak Oleh", printedBy),
                new ReportDocument.MetadataItem("Role", role),
                new ReportDocument.MetadataItem("Waktu Cetak", LocalDateTime.now().format(PRINT_TIME_FMT)),
                new ReportDocument.MetadataItem("Filter Status", statusFilter)
        );

        List<ReportDocument.SummaryItem> summaries = List.of(
                new ReportDocument.SummaryItem("Total Match", String.valueOf(rows.size())),
                new ReportDocument.SummaryItem("Selesai", String.valueOf(selesai)),
                new ReportDocument.SummaryItem("Live", String.valueOf(live)),
                new ReportDocument.SummaryItem("Terjadwal", String.valueOf(terjadwal))
        );

        List<String> headers = List.of(
                "No", "Kode", "Babak", "Jadwal", "Tim A", "Skor", "Tim B", "Pemenang", "Status & Format"
        );
        List<Double> weights = List.of(0.45, 0.95, 1.35, 1.10, 1.45, 0.65, 1.45, 1.35, 1.25);

        return new ReportDocument(
                "LAPORAN RESMI JADWAL & HASIL PERTANDINGAN",
                "Rekapitulasi Pertandingan Esports Liga & Playoffs (SI-PEKA)",
                metadata,
                summaries,
                headers,
                weights,
                rows
        );
    }

    private static String resolveWinnerText(Pertandingan m) {
        if (!m.isSelesai()) {
            return "-";
        }
        if (m.isTimAMenang()) {
            return nonBlank(m.getNamaTimA(), "-");
        }
        if (m.isTimBMenang()) {
            return nonBlank(m.getNamaTimB(), "-");
        }
        return nonBlank(m.getNamaPemenang(), "-");
    }

    private static String formatJadwal(String tanggal, String waktu) {
        String tglText = "-";
        if (tanggal != null && !tanggal.isBlank() && !"-".equals(tanggal.trim())) {
            String trimmed = tanggal.trim();
            try {
                LocalDate date = LocalDate.parse(trimmed);
                tglText = String.format("%02d %s %d",
                        date.getDayOfMonth(), BULAN_ID[date.getMonthValue() - 1], date.getYear());
            } catch (DateTimeParseException e) {
                tglText = trimmed;
            }
        }
        String jamText = "";
        if (waktu != null && !waktu.isBlank() && !"-".equals(waktu.trim())) {
            String trimmed = waktu.trim();
            jamText = trimmed.length() >= 5 ? trimmed.substring(0, 5) : trimmed;
        }
        return jamText.isEmpty() ? tglText : tglText + " " + jamText;
    }

    private static String nonBlank(String value, String fallback) {
        return value != null && !value.isBlank() ? value.trim() : fallback;
    }

    public record Input(
            List<Pertandingan> matches,
            String activeStatusFilter,
            String printedBy,
            String userRole) {
    }
}
