package com.sipeka.client.report.kompetisi;

import java.util.List;
import java.util.Objects;

/**
 * SRP: model data immutable untuk seluruh konten dokumen laporan (judul, metadata,
 * ringkasan KPI, tabel utama, serta seksi tabel tambahan seperti Playoffs Bracket).
 */
public record ReportDocument(
        String title,
        String subtitle,
        List<MetadataItem> metadata,
        List<SummaryItem> summaries,
        TableSection primaryTable,
        List<TableSection> extraSections) {

    public ReportDocument {
        title = nonBlankOrDefault(title, "Laporan SI-PEKA");
        subtitle = subtitle != null ? subtitle : "";
        metadata = metadata != null ? List.copyOf(metadata) : List.of();
        summaries = summaries != null ? List.copyOf(summaries) : List.of();
        primaryTable = Objects.requireNonNull(primaryTable, "primaryTable");
        extraSections = extraSections != null ? List.copyOf(extraSections) : List.of();
    }

    public ReportDocument(String title,
                          String subtitle,
                          List<MetadataItem> metadata,
                          List<SummaryItem> summaries,
                          List<String> headers,
                          List<Double> columnWeights,
                          List<List<String>> rows) {
        this(title, subtitle, metadata, summaries,
                new TableSection(null, headers, columnWeights, rows), List.of());
    }

    private static String nonBlankOrDefault(String value, String fallback) {
        return value != null && !value.isBlank() ? value : fallback;
    }

    public record MetadataItem(String label, String value) {
        public MetadataItem {
            label = label != null ? label : "-";
            value = value != null && !value.isBlank() ? value : "-";
        }
    }

    public record SummaryItem(String label, String value) {
        public SummaryItem {
            label = label != null ? label : "-";
            value = value != null && !value.isBlank() ? value : "0";
        }
    }

    public record TableSection(
            String sectionTitle,
            List<String> headers,
            List<Double> columnWeights,
            List<List<String>> rows) {

        public TableSection {
            sectionTitle = sectionTitle != null ? sectionTitle : "";
            headers = headers != null ? List.copyOf(headers) : List.of();
            columnWeights = columnWeights != null ? List.copyOf(columnWeights) : List.of();
            if (rows == null) {
                rows = List.of();
            } else {
                rows = rows.stream()
                        .map(row -> row != null ? List.copyOf(row) : List.<String>of())
                        .toList();
            }
        }
    }
}
