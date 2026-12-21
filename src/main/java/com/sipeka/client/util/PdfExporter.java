package com.sipeka.client.util;

import com.lowagie.text.*;
import com.lowagie.text.pdf.*;

import javax.swing.*;
import javax.swing.table.TableModel;
import java.awt.Color;
import java.awt.Component;
import java.io.*;
import java.text.*;
import java.util.*;

public final class PdfExporter {

    private PdfExporter() {
    }

    // ---------- Warna desain ----------
    private static final Color BANNER_BG = new Color(30, 41, 59);      // #1E293B
    private static final Color HEADER_BG = new Color(30, 58, 138);     // #1E3A8A
    private static final Color ZEBRA_BG = new Color(248, 250, 252);    // #F8FAFC
    private static final Color TOTAL_BG = new Color(239, 246, 255);    // #EFF6FF
    private static final Color BORDER_LINE = new Color(226, 232, 240); // #E2E8F0
    private static final Color TEXT_MUTED = new Color(100, 110, 120);
    private static final Color GREEN_TEXT = new Color(21, 128, 61);    // #15803D
    private static final Color RED_TEXT = new Color(185, 28, 28);      // #B91C1C

    public static void exportTable(Component parent, JTable table, String title) {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Simpan Laporan PDF");
        chooser.setSelectedFile(new File(sanitizeFileName(title) + ".pdf"));
        int result = chooser.showSaveDialog(parent);
        if (result != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File file = chooser.getSelectedFile();
        try {
            export(table, title, file);
            JOptionPane.showMessageDialog(parent,
                    "Laporan berhasil diekspor ke:\n" + file.getAbsolutePath(),
                    "Ekspor PDF", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception e) {
            JOptionPane.showMessageDialog(parent,
                    "Gagal mengekspor PDF: " + e.getMessage(),
                    "Ekspor PDF", JOptionPane.ERROR_MESSAGE);
        }
    }

    public static void export(JTable table, String title, File file) throws Exception {
        // Pass 1: hitung total halaman
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        int totalPages = countPages(table, title, baos);

        // Pass 2: tulis file asli dengan total halaman yang diketahui
        try (FileOutputStream fos = new FileOutputStream(file)) {
            writePdf(table, title, fos, totalPages);
        }
    }

    private static int countPages(JTable table, String title, OutputStream os) throws Exception {
        Document doc = new Document(PageSize.A4.rotate(), 40, 40, 60, 60);
        PdfWriter writer = PdfWriter.getInstance(doc, os);
        doc.open();
        buildContent(doc, table, title, 0, null);
        doc.close();
        return writer.getPageNumber();
    }

    private static void writePdf(JTable table, String title, OutputStream os, int totalPages) throws Exception {
        Document doc = new Document(PageSize.A4.rotate(), 40, 40, 60, 60);
        PdfWriter writer = PdfWriter.getInstance(doc, os);
        writer.setPageEvent(new FooterPageEvent(totalPages));
        doc.open();
        buildContent(doc, table, title, totalPages, writer);
        doc.close();
    }

    private static void buildContent(Document doc, JTable table, String title, int totalPages, PdfWriter writer) throws Exception {
        // ===== Banner Kop Laporan =====
        PdfPTable banner = new PdfPTable(1);
        banner.setWidthPercentage(100);
        PdfPCell bannerCell = new PdfPCell();
        bannerCell.setBackgroundColor(BANNER_BG);
        bannerCell.setBorder(PdfPCell.NO_BORDER);
        bannerCell.setPadding(14);
        Paragraph brand = new Paragraph("SI-PEKA", new Font(Font.HELVETICA, 20, Font.BOLD, Color.WHITE));
        Paragraph sub = new Paragraph("Sistem Pengelolaan Kompetisi Esports & Kas - Politeknik Negeri Indramayu",
                new Font(Font.HELVETICA, 8.5f, Font.NORMAL, new Color(190, 200, 210)));
        sub.setSpacingBefore(2);
        bannerCell.addElement(brand);
        bannerCell.addElement(sub);
        banner.addCell(bannerCell);
        doc.add(banner);

        // ===== Judul + Tanggal cetak =====
        Paragraph titleP = new Paragraph(title, new Font(Font.HELVETICA, 15, Font.BOLD, BANNER_BG));
        titleP.setSpacingBefore(12);
        titleP.setSpacingAfter(2);
        doc.add(titleP);

        Date now = new Date();
        SimpleDateFormat sdf = new SimpleDateFormat("dd MMMM yyyy HH:mm", new Locale("id", "ID"));
        Paragraph dateP = new Paragraph("Dicetak pada: " + sdf.format(now) + " WIB",
                new Font(Font.HELVETICA, 8, Font.ITALIC, TEXT_MUTED));
        dateP.setSpacingAfter(8);
        doc.add(dateP);

        // ===== Garis pemisah tipis =====
        PdfPTable sep = new PdfPTable(1);
        sep.setWidthPercentage(100);
        PdfPCell sc = new PdfPCell();
        sc.setBorder(PdfPCell.BOTTOM);
        sc.setBorderColorBottom(BORDER_LINE);
        sc.setBorderWidthBottom(0.7f);
        sc.setPadding(0);
        sc.setMinimumHeight(1);
        sep.addCell(sc);
        doc.add(sep);

        // ===== Tabel data =====
        TableModel model = table.getModel();
        int cols = model.getColumnCount();
        boolean[] isNumeric = new boolean[cols];
        boolean[] isCurrency = new boolean[cols];
        for (int c = 0; c < cols; c++) {
            Class<?> colClass = model.getColumnClass(c);
            isNumeric[c] = Number.class.isAssignableFrom(colClass);
            String name = model.getColumnName(c);
            isCurrency[c] = isNumeric[c] && (name.toLowerCase().contains("kas")
                    || name.toLowerCase().contains("saldo")
                    || name.toLowerCase().contains("biaya")
                    || name.toLowerCase().contains("nominal"));
        }

        float[] colWidths = computeColumnWidths(table, model, cols);
        PdfPTable pdfTable = new PdfPTable(cols);
        pdfTable.setWidthPercentage(100);
        pdfTable.setWidths(colWidths);
        pdfTable.setSpacingBefore(6);
        pdfTable.setHeaderRows(1);

        Font headerFont = new Font(Font.HELVETICA, 9, Font.BOLD, Color.WHITE);
        for (int c = 0; c < cols; c++) {
            PdfPCell hcell = new PdfPCell(new Phrase(model.getColumnName(c), headerFont));
            hcell.setBackgroundColor(HEADER_BG);
            hcell.setHorizontalAlignment(Element.ALIGN_CENTER);
            hcell.setVerticalAlignment(Element.ALIGN_MIDDLE);
            hcell.setPaddingTop(7);
            hcell.setPaddingBottom(7);
            hcell.setPaddingLeft(5);
            hcell.setPaddingRight(5);
            hcell.setBorder(PdfPCell.BOTTOM);
            hcell.setBorderColorBottom(HEADER_BG);
            hcell.setBorderWidthBottom(1f);
            pdfTable.addCell(hcell);
        }

        Font bodyFont = new Font(Font.HELVETICA, 8.5f, Font.NORMAL, new Color(30, 41, 59));
        Font bodyBold = new Font(Font.HELVETICA, 8.5f, Font.BOLD, new Color(30, 41, 59));

        long[] totals = new long[cols];
        boolean[] hasTotal = new boolean[cols];

        for (int r = 0; r < table.getRowCount(); r++) {
            for (int c = 0; c < cols; c++) {
                Object val = table.getValueAt(r, c);
                String text = formatCellValue(val, isCurrency[c]);

                PdfPCell cell = new PdfPCell(new Phrase(text, bodyFont));
                cell.setPaddingTop(5);
                cell.setPaddingBottom(5);
                cell.setPaddingLeft(5);
                cell.setPaddingRight(5);

                // Hanya border horizontal bawah, tanpa border vertikal tebal
                cell.setBorder(PdfPCell.BOTTOM);
                cell.setBorderColorBottom(BORDER_LINE);
                cell.setBorderWidthBottom(0.5f);

                // Zebra striping lembut
                if (r % 2 == 1) {
                    cell.setBackgroundColor(ZEBRA_BG);
                } else {
                    cell.setBackgroundColor(Color.WHITE);
                }

                // Penyesuaian warna & gaya teks
                if (isCurrency[c] && val instanceof Number n) {
                    cell.setHorizontalAlignment(Element.ALIGN_RIGHT);
                    long v = n.longValue();
                    if (v < 0) {
                        cell.setPhrase(new Phrase(text, new Font(Font.HELVETICA, 8.5f, Font.BOLD, RED_TEXT)));
                    }
                    totals[c] += v;
                    hasTotal[c] = true;
                } else if ("MASUK".equalsIgnoreCase(text)) {
                    cell.setHorizontalAlignment(Element.ALIGN_CENTER);
                    cell.setPhrase(new Phrase(text, new Font(Font.HELVETICA, 8.5f, Font.BOLD, GREEN_TEXT)));
                } else if ("KELUAR".equalsIgnoreCase(text)) {
                    cell.setHorizontalAlignment(Element.ALIGN_CENTER);
                    cell.setPhrase(new Phrase(text, new Font(Font.HELVETICA, 8.5f, Font.BOLD, RED_TEXT)));
                } else if (isNumeric[c]) {
                    cell.setHorizontalAlignment(Element.ALIGN_RIGHT);
                } else {
                    cell.setHorizontalAlignment(Element.ALIGN_LEFT);
                }

                pdfTable.addCell(cell);
            }
        }

        // ===== Baris TOTAL =====
        boolean anyTotal = false;
        for (boolean b : hasTotal) {
            if (b) {
                anyTotal = true;
                break;
            }
        }
        if (anyTotal) {
            PdfPCell totalLabel = new PdfPCell(new Phrase("TOTAL", bodyBold));
            totalLabel.setBackgroundColor(TOTAL_BG);
            totalLabel.setBorder(PdfPCell.TOP);
            totalLabel.setBorderColorTop(HEADER_BG);
            totalLabel.setBorderWidthTop(1f);
            totalLabel.setPaddingTop(6);
            totalLabel.setPaddingBottom(6);
            totalLabel.setPaddingLeft(5);
            totalLabel.setPaddingRight(5);
            totalLabel.setHorizontalAlignment(Element.ALIGN_RIGHT);
            pdfTable.addCell(totalLabel);

            for (int c = 1; c < cols; c++) {
                if (hasTotal[c]) {
                    PdfPCell tc = new PdfPCell(new Phrase(formatRupiah(totals[c]), bodyBold));
                    tc.setBackgroundColor(TOTAL_BG);
                    tc.setBorder(PdfPCell.TOP);
                    tc.setBorderColorTop(HEADER_BG);
                    tc.setBorderWidthTop(1f);
                    tc.setPaddingTop(6);
                    tc.setPaddingBottom(6);
                    tc.setPaddingLeft(5);
                    tc.setPaddingRight(5);
                    tc.setHorizontalAlignment(Element.ALIGN_RIGHT);
                    pdfTable.addCell(tc);
                } else {
                    PdfPCell ec = new PdfPCell(new Phrase(""));
                    ec.setBackgroundColor(TOTAL_BG);
                    ec.setBorder(PdfPCell.TOP);
                    ec.setBorderColorTop(HEADER_BG);
                    ec.setPaddingTop(6);
                    ec.setPaddingBottom(6);
                    ec.setPaddingLeft(5);
                    ec.setPaddingRight(5);
                    pdfTable.addCell(ec);
                }
            }
        }

        doc.add(pdfTable);
    }

    private static float[] computeColumnWidths(JTable table, TableModel model, int cols) {
        float[] weights = new float[cols];
        for (int c = 0; c < cols; c++) {
            float w = model.getColumnName(c).length() * 2.2f;
            int sample = Math.min(table.getRowCount(), 15);
            for (int r = 0; r < sample; r++) {
                Object v = table.getValueAt(r, c);
                if (v != null) {
                    w = Math.max(w, String.valueOf(v).length() * 1.9f);
                }
            }
            weights[c] = Math.max(w, 14f);
        }
        float sum = 0;
        for (float w : weights) sum += w;
        float[] widths = new float[cols];
        for (int c = 0; c < cols; c++) {
            widths[c] = weights[c] / sum * 100f;
        }
        return widths;
    }

    private static String formatCellValue(Object val, boolean isCurrency) {
        if (val == null) return "";
        if (isCurrency && val instanceof Number) {
            return formatRupiah(((Number) val).longValue());
        }
        return String.valueOf(val);
    }

    private static String formatRupiah(long v) {
        if (v < 0) return "-Rp " + fmt(Math.abs(v));
        return "Rp " + fmt(v);
    }

    private static final DecimalFormat RUPIAH = new DecimalFormat("#,##0",
            DecimalFormatSymbols.getInstance(new Locale("id", "ID")));

    private static String fmt(long v) {
        return RUPIAH.format(v);
    }

    private static String sanitizeFileName(String name) {
        StringBuilder sb = new StringBuilder();
        for (char ch : name.toCharArray()) {
            if (Character.isLetterOrDigit(ch) || ch == ' ' || ch == '-' || ch == '_') {
                sb.append(ch);
            } else {
                sb.append('_');
            }
        }
        return sb.toString().trim();
    }

    // ---------- Footer halaman ----------
    private static class FooterPageEvent extends PdfPageEventHelper {
        private final int totalPages;

        FooterPageEvent(int totalPages) {
            this.totalPages = totalPages;
        }

        @Override
        public void onEndPage(PdfWriter writer, Document document) {
            PdfContentByte cb = writer.getDirectContent();
            cb.saveState();

            float y = document.bottomMargin() - 12;
            cb.setColorStroke(BORDER_LINE);
            cb.setLineWidth(0.5f);
            cb.moveTo(document.leftMargin(), y);
            cb.lineTo(document.right(), y);
            cb.stroke();

            try {
                cb.beginText();
                cb.setFontAndSize(BaseFont.createFont(BaseFont.HELVETICA, BaseFont.WINANSI, BaseFont.NOT_EMBEDDED), 7);
                cb.setColorFill(TEXT_MUTED);
                cb.showTextAligned(PdfContentByte.ALIGN_LEFT,
                        "Dokumen digenerate otomatis oleh SI-PEKA",
                        document.leftMargin(), y - 10, 0);
                String pageText = "Halaman " + writer.getPageNumber() + " dari " + totalPages;
                cb.showTextAligned(PdfContentByte.ALIGN_RIGHT,
                        pageText,
                        document.right(), y - 10, 0);
                cb.endText();
            } catch (Exception ignored) {
            }

            cb.restoreState();
        }
    }
}
