package com.sipeka.client.util;

import com.lowagie.text.*;
import com.lowagie.text.pdf.*;

import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.TableModel;
import java.awt.Color;
import java.awt.Component;
import java.io.*;
import java.text.*;
import java.util.*;

public final class PdfExporter {

    private PdfExporter() {
    }

    // ---------- Warna desain (tema gelap esports SI-PEKA) ----------
    private static final Color BANNER_BG = new Color(30, 41, 59);       // #1E293B
    private static final Color HEADER_BG = new Color(30, 58, 138);     // #1E3A8A
    private static final Color ZEBRA_BG = new Color(248, 250, 252);    // #F8FAFC
    private static final Color TOTAL_BG = new Color(239, 246, 255);    // #EFF6FF
    private static final Color BORDER_LINE = new Color(203, 213, 225); // #CBD5E1
    private static final Color TEXT_MUTED = new Color(100, 116, 139);  // #64748B
    private static final Color GREEN_TEXT = new Color(21, 128, 61);    // #15803D
    private static final Color GREEN_TINT = new Color(220, 252, 231);  // #DCFCE7
    private static final Color RED_TEXT = new Color(185, 28, 28);      // #B91C1C
    private static final Color RED_TINT = new Color(254, 226, 226);    // #FEE2E2
    private static final Color AMBER_TEXT = new Color(180, 83, 9);     // #B45309
    private static final Color AMBER_TINT = new Color(253, 230, 138);  // #FDE68A
    private static final Color INDIGO_TEXT = new Color(99, 102, 241);  // #6366F1
    private static final Color INDIGO_TINT = new Color(232, 234, 254); // #E0E7FF
    private static final Color ACCENT_LINE = new Color(124, 58, 237);  // #7C3AED
    private static final Color DARK_TEXT = new Color(15, 23, 42);      // #0F172A

    public static void exportTable(Component parent, JTable table, String title) {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Simpan Laporan PDF");
        chooser.setSelectedFile(new File(sanitizeFileName(title) + ".pdf"));
        chooser.setFileFilter(new FileNameExtensionFilter("PDF Document (*.pdf)", "pdf"));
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
        Document doc = new Document(PageSize.A4.rotate(), 28, 28, 24, 34);
        PdfWriter writer = PdfWriter.getInstance(doc, os);
        writer.setPageEvent(new FooterPageEvent(0));
        doc.open();
        buildContent(doc, table, title, 0, null);
        doc.close();
        return writer.getPageNumber();
    }

    private static void writePdf(JTable table, String title, OutputStream os, int totalPages) throws Exception {
        Document doc = new Document(PageSize.A4.rotate(), 28, 28, 24, 34);
        PdfWriter writer = PdfWriter.getInstance(doc, os);
        writer.setPageEvent(new FooterPageEvent(totalPages));
        doc.open();
        buildContent(doc, table, title, totalPages, writer);
        doc.close();
    }

    // ============================================================
    // Deteksi jenis tabel untuk styling yang sesuai
    // ============================================================
    private static boolean isArusKasTable(TableModel model) {
        String[] names = {"Tanggal & Waktu", "No. Transaksi", "Kategori", "Jenis", "Metode",
                "Kas Masuk", "Biaya Admin", "Kas Keluar", "Nominal Bersih", "Saldo Berjalan"};
        if (model.getColumnCount() < names.length) return false;
        for (int i = 0; i < names.length; i++) {
            if (!names[i].equalsIgnoreCase(model.getColumnName(i))) return false;
        }
        return true;
    }

    private static boolean isKompetisiTable(TableModel model) {
        String[] names = {"Peringkat", "Nama Tim", "Singkatan", "Main", "Menang", "Kalah",
                "Game Menang", "Game Kalah", "Selisih Game", "Poin", "Status Fase"};
        if (model.getColumnCount() < names.length) return false;
        for (int i = 0; i < names.length; i++) {
            if (!names[i].equalsIgnoreCase(model.getColumnName(i))) return false;
        }
        return true;
    }

    private static void buildContent(Document doc, JTable table, String title, int totalPages, PdfWriter writer) throws Exception {
        TableModel model = table.getModel();
        int cols = model.getColumnCount();
        boolean isArusKas = isArusKasTable(model);
        boolean isKompetisi = isKompetisiTable(model);

        // ---------- Warna & font ----------
        Font brandFont = new Font(Font.HELVETICA, 17, Font.BOLD, Color.WHITE);
        Font subFont = new Font(Font.HELVETICA, 7.5f, Font.NORMAL, new Color(190, 200, 210));
        Font titleFont = new Font(Font.HELVETICA, 13, Font.BOLD, DARK_TEXT);
        Font dateFont = new Font(Font.HELVETICA, 7f, Font.ITALIC, TEXT_MUTED);
        Font headerFont = new Font(Font.HELVETICA, 7.5f, Font.BOLD, Color.WHITE);
        Font bodyFont = new Font(Font.HELVETICA, 7.5f, Font.NORMAL, DARK_TEXT);
        Font bodyBold = new Font(Font.HELVETICA, 7.5f, Font.BOLD, DARK_TEXT);
        Font kpiTitleFont = new Font(Font.HELVETICA, 6.5f, Font.BOLD, TEXT_MUTED);
        Font kpiValueFont = new Font(Font.HELVETICA, 9f, Font.BOLD, DARK_TEXT);

        // ---------- Tanggal cetak ----------
        Date now = new Date();
        SimpleDateFormat sdf = new SimpleDateFormat("dd MMMM yyyy • HH:mm", new Locale("id", "ID"));
        String cetakTanggal = sdf.format(now) + " WIB";

        // ===== Banner Kop Laporan (2 kolom) =====
        PdfPTable banner = new PdfPTable(2);
        banner.setWidthPercentage(100);
        banner.setWidths(new float[]{70f, 30f});
        banner.setSpacingAfter(6);

        // Kolom kiri: identitas SI-PEKA
        PdfPCell leftCell = new PdfPCell();
        leftCell.setBorder(PdfPCell.NO_BORDER);
        leftCell.setBackgroundColor(BANNER_BG);
        leftCell.setPaddingLeft(8);
        leftCell.setPaddingRight(12);
        leftCell.setPaddingTop(8);
        leftCell.setPaddingBottom(8);
        Paragraph brand = new Paragraph("SI-PEKA", brandFont);
        Paragraph sub = new Paragraph("Sistem Pengelolaan Kompetisi Esports & Kas • Politeknik Negeri Indramayu", subFont);
        sub.setSpacingBefore(1);
        leftCell.addElement(brand);
        leftCell.addElement(sub);
        banner.addCell(leftCell);

        // Kolom kanan: info cetak (rata kanan)
        PdfPCell rightCell = new PdfPCell();
        rightCell.setBorder(PdfPCell.NO_BORDER);
        rightCell.setBackgroundColor(BANNER_BG);
        rightCell.setPaddingLeft(8);
        rightCell.setPaddingRight(12);
        rightCell.setPaddingTop(8);
        rightCell.setPaddingBottom(8);
        rightCell.setHorizontalAlignment(Element.ALIGN_RIGHT);
        Paragraph dicetak = new Paragraph("DICETAK PADA", new Font(Font.HELVETICA, 6.5f, Font.BOLD, new Color(190, 200, 210)));
        Paragraph tanggal = new Paragraph(cetakTanggal, dateFont);
        int totalRows = table.getRowCount();
        Paragraph totalData = new Paragraph("Total: " + totalRows + " baris", new Font(Font.HELVETICA, 7f, Font.BOLD, new Color(190, 200, 210)));
        tanggal.setSpacingBefore(1);
        totalData.setSpacingBefore(1);
        rightCell.addElement(dicetak);
        rightCell.addElement(tanggal);
        rightCell.addElement(totalData);
        banner.addCell(rightCell);
        doc.add(banner);

        // Garis aksen ungu di bawah banner
        PdfPTable accentLine = new PdfPTable(1);
        accentLine.setWidthPercentage(100);
        PdfPCell accCell = new PdfPCell();
        accCell.setBorder(PdfPCell.NO_BORDER);
        accCell.setBorderWidthBottom(3f);
        accCell.setBorderColorBottom(ACCENT_LINE);
        accCell.setPadding(0);
        accCell.setMinimumHeight(1);
        accentLine.addCell(accCell);
        doc.add(accentLine);

        // ===== Judul laporan =====
        Paragraph titleP = new Paragraph(title, titleFont);
        titleP.setSpacingBefore(6);
        titleP.setSpacingAfter(4);
        doc.add(titleP);

        // ===== Strip Kartu Ringkasan (KPI) di halaman 1 =====
        if (isArusKas || isKompetisi) {
            PdfPTable kpiStrip = new PdfPTable(isArusKas ? 4 : 4);
            kpiStrip.setWidthPercentage(100);
            kpiStrip.setSpacingAfter(6);

            if (isArusKas) {
                // Hitung total dari isi tabel
                long totalMasuk = 0, totalAdmin = 0, totalKeluar = 0, totalBersih = 0;
                for (int r = 0; r < table.getRowCount(); r++) {
                    totalMasuk += toLong(table.getValueAt(r, 5));
                    totalAdmin += toLong(table.getValueAt(r, 6));
                    totalKeluar += toLong(table.getValueAt(r, 7));
                    totalBersih += toLong(table.getValueAt(r, 8));
                }
                addKpiCard(kpiStrip, "Total Kas Masuk", formatRupiah(totalMasuk), GREEN_TEXT, GREEN_TINT, kpiTitleFont, kpiValueFont);
                addKpiCard(kpiStrip, "Total Biaya Admin", formatRupiah(totalAdmin), AMBER_TEXT, AMBER_TINT, kpiTitleFont, kpiValueFont);
                addKpiCard(kpiStrip, "Total Kas Keluar", formatRupiah(totalKeluar), RED_TEXT, RED_TINT, kpiTitleFont, kpiValueFont);
                addKpiCard(kpiStrip, "Arus Kas Bersih", formatRupiah(totalBersih), INDIGO_TEXT, INDIGO_TINT, kpiTitleFont, kpiValueFont);
            } else if (isKompetisi) {
                int totalTim = table.getRowCount();
                int lolos = 0, eliminasi = 0;
                String pemimpin = "-";
                for (int r = 0; r < table.getRowCount(); r++) {
                    String status = String.valueOf(table.getValueAt(r, 10));
                    if ("LOLOS PLAYOFFS".equalsIgnoreCase(status)) lolos++;
                    if ("ELIMINASI".equalsIgnoreCase(status)) eliminasi++;
                    if (r == 0) pemimpin = String.valueOf(table.getValueAt(r, 1));
                }
                addKpiCard(kpiStrip, "Total Tim", String.valueOf(totalTim), INDIGO_TEXT, INDIGO_TINT, kpiTitleFont, kpiValueFont);
                addKpiCard(kpiStrip, "Lolos Playoffs", String.valueOf(lolos), GREEN_TEXT, GREEN_TINT, kpiTitleFont, kpiValueFont);
                addKpiCard(kpiStrip, "Eliminasi", String.valueOf(eliminasi), RED_TEXT, RED_TINT, kpiTitleFont, kpiValueFont);
                addKpiCard(kpiStrip, "Pemimpin Klasemen", pemimpin, AMBER_TEXT, AMBER_TINT, kpiTitleFont, kpiValueFont);
            }
            doc.add(kpiStrip);
        }

        // ===== Tabel data =====
        boolean[] isNumeric = new boolean[cols];
        boolean[] isCurrency = new boolean[cols];
        for (int c = 0; c < cols; c++) {
            Class<?> colClass = model.getColumnClass(c);
            isNumeric[c] = Number.class.isAssignableFrom(colClass);
            String name = model.getColumnName(c).toLowerCase();
            isCurrency[c] = isNumeric[c] && (name.contains("kas")
                    || name.contains("saldo")
                    || name.contains("biaya")
                    || name.contains("nominal"));
        }

        float[] colWidths = computeColumnWidths(table, model, cols, isArusKas, isKompetisi);
        PdfPTable pdfTable = new PdfPTable(cols);
        pdfTable.setWidthPercentage(100);
        pdfTable.setWidths(colWidths);
        pdfTable.setSpacingBefore(4);
        pdfTable.setHeaderRows(1);
        pdfTable.setKeepTogether(false);

        // Header tabel (ulang di setiap halaman)
        for (int c = 0; c < cols; c++) {
            PdfPCell hcell = new PdfPCell(new Phrase(model.getColumnName(c), headerFont));
            hcell.setBackgroundColor(HEADER_BG);
            hcell.setHorizontalAlignment(getHeaderAlign(c, isArusKas, isKompetisi));
            hcell.setVerticalAlignment(Element.ALIGN_MIDDLE);
            hcell.setPaddingTop(3.5f);
            hcell.setPaddingBottom(3.5f);
            hcell.setPaddingLeft(5);
            hcell.setPaddingRight(5);
            hcell.setBorder(PdfPCell.BOTTOM);
            hcell.setBorderColorBottom(HEADER_BG);
            hcell.setBorderWidthBottom(1f);
            hcell.setNoWrap(shouldNoWrap(c, isArusKas, isKompetisi));
            pdfTable.addCell(hcell);
        }

        long[] totals = new long[cols];
        boolean[] hasTotal = new boolean[cols];

        for (int r = 0; r < table.getRowCount(); r++) {
            for (int c = 0; c < cols; c++) {
                Object val = table.getValueAt(r, c);
                String text = formatCellValue(val, isCurrency[c]);

                PdfPCell cell = new PdfPCell(new Phrase(text, bodyFont));
                cell.setPaddingTop(3.5f);
                cell.setPaddingBottom(3.5f);
                cell.setPaddingLeft(5);
                cell.setPaddingRight(5);
                cell.setBorder(PdfPCell.BOTTOM);
                cell.setBorderColorBottom(BORDER_LINE);
                cell.setBorderWidthBottom(0.5f);

                // Zebra striping lembut
                if (r % 2 == 1) {
                    cell.setBackgroundColor(ZEBRA_BG);
                } else {
                    cell.setBackgroundColor(Color.WHITE);
                }

                // Alignment & badge styling
                if (isCurrency[c] && val instanceof Number n) {
                    cell.setHorizontalAlignment(Element.ALIGN_RIGHT);
                    long v = n.longValue();
                    if (v < 0) {
                        cell.setPhrase(new Phrase(text, new Font(Font.HELVETICA, 7.5f, Font.BOLD, RED_TEXT)));
                    }
                    totals[c] += v;
                    hasTotal[c] = true;
                } else if ("MASUK".equalsIgnoreCase(text)) {
                    cell.setHorizontalAlignment(Element.ALIGN_CENTER);
                    cell.setBackgroundColor(GREEN_TINT);
                    cell.setPhrase(new Phrase(text, new Font(Font.HELVETICA, 7.5f, Font.BOLD, GREEN_TEXT)));
                } else if ("KELUAR".equalsIgnoreCase(text)) {
                    cell.setHorizontalAlignment(Element.ALIGN_CENTER);
                    cell.setBackgroundColor(RED_TINT);
                    cell.setPhrase(new Phrase(text, new Font(Font.HELVETICA, 7.5f, Font.BOLD, RED_TEXT)));
                } else if ("LOLOS PLAYOFFS".equalsIgnoreCase(text)) {
                    cell.setHorizontalAlignment(Element.ALIGN_CENTER);
                    cell.setBackgroundColor(GREEN_TINT);
                    cell.setPhrase(new Phrase(text, new Font(Font.HELVETICA, 7.5f, Font.BOLD, GREEN_TEXT)));
                } else if ("ELIMINASI".equalsIgnoreCase(text)) {
                    cell.setHorizontalAlignment(Element.ALIGN_CENTER);
                    cell.setBackgroundColor(RED_TINT);
                    cell.setPhrase(new Phrase(text, new Font(Font.HELVETICA, 7.5f, Font.BOLD, RED_TEXT)));
                } else if ("TERVALIDASI".equalsIgnoreCase(text)) {
                    cell.setHorizontalAlignment(Element.ALIGN_CENTER);
                    cell.setBackgroundColor(GREEN_TINT);
                    cell.setPhrase(new Phrase(text, new Font(Font.HELVETICA, 7.5f, Font.BOLD, GREEN_TEXT)));
                } else if ("DITOLAK".equalsIgnoreCase(text) || "PENDING".equalsIgnoreCase(text) || "MENUNGGU".equalsIgnoreCase(text)) {
                    cell.setHorizontalAlignment(Element.ALIGN_CENTER);
                    cell.setBackgroundColor(AMBER_TINT);
                    cell.setPhrase(new Phrase(text, new Font(Font.HELVETICA, 7.5f, Font.BOLD, AMBER_TEXT)));
                } else if (isNumeric[c]) {
                    cell.setHorizontalAlignment(Element.ALIGN_RIGHT);
                } else if (r < 3 && isKompetisi && c == 0) {
                    // Peringkat 1-3: bold gelap
                    cell.setHorizontalAlignment(Element.ALIGN_CENTER);
                    cell.setPhrase(new Phrase(text, new Font(Font.HELVETICA, 7.5f, Font.BOLD, DARK_TEXT)));
                } else {
                    cell.setHorizontalAlignment(getBodyAlign(c, isArusKas, isKompetisi));
                }

                pdfTable.addCell(cell);
            }
        }

        // ===== Baris TOTAL (hanya Arus Kas) =====
        if (isArusKas) {
            boolean anyTotal = false;
            for (boolean b : hasTotal) {
                if (b) { anyTotal = true; break; }
            }
            if (anyTotal) {
                PdfPCell totalLabel = new PdfPCell(new Phrase("TOTAL", bodyBold));
                totalLabel.setBackgroundColor(TOTAL_BG);
                totalLabel.setBorder(PdfPCell.TOP);
                totalLabel.setBorderColorTop(HEADER_BG);
                totalLabel.setBorderWidthTop(1f);
                totalLabel.setPaddingTop(4);
                totalLabel.setPaddingBottom(4);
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
                        tc.setPaddingTop(4);
                        tc.setPaddingBottom(4);
                        tc.setPaddingLeft(5);
                        tc.setPaddingRight(5);
                        tc.setHorizontalAlignment(Element.ALIGN_RIGHT);
                        pdfTable.addCell(tc);
                    } else {
                        PdfPCell ec = new PdfPCell(new Phrase(""));
                        ec.setBackgroundColor(TOTAL_BG);
                        ec.setBorder(PdfPCell.TOP);
                        ec.setBorderColorTop(HEADER_BG);
                        ec.setPaddingTop(4);
                        ec.setPaddingBottom(4);
                        ec.setPaddingLeft(5);
                        ec.setPaddingRight(5);
                        pdfTable.addCell(ec);
                    }
                }
            }
        }

        doc.add(pdfTable);
    }

    private static void addKpiCard(PdfPTable kpiStrip, String label, String value,
                                   Color accentColor, Color tintColor,
                                   Font kpiTitleFont, Font kpiValueFont) {
        PdfPCell card = new PdfPCell();
        card.setBorder(PdfPCell.NO_BORDER);
        cellSetBackground(card, tintColor);
        cellSetBorder(card, accentColor, 2f, Element.ALIGN_LEFT);
        card.setPaddingLeft(4);
        card.setPaddingRight(6);
        card.setPaddingTop(4);
        card.setPaddingBottom(6);

        Paragraph lbl = new Paragraph(label, kpiTitleFont);
        lbl.setSpacingAfter(1);
        Paragraph val = new Paragraph(value, kpiValueFont);
        card.addElement(lbl);
        card.addElement(val);
        kpiStrip.addCell(card);
    }

    private static void cellSetBackground(PdfPCell cell, Color color) {
        try {
            java.lang.reflect.Method m = PdfPCell.class.getMethod("setBackgroundColor", Color.class);
            m.invoke(cell, color);
        } catch (Exception ignored) {
            cell.setBackgroundColor(color);
        }
    }

    private static void cellSetBorder(PdfPCell cell, Color color, float width, int align) {
        try {
            cell.setBorderWidthLeft(width);
            cell.setBorderColorLeft(color);
            cell.setBorder(PdfPCell.LEFT);
        } catch (Exception ignored) {
        }
    }

    private static long toLong(Object val) {
        if (val instanceof Number n) return n.longValue();
        try {
            return Long.parseLong(String.valueOf(val).replaceAll("[^0-9-]", ""));
        } catch (Exception e) {
            return 0;
        }
    }

    private static int getHeaderAlign(int col, boolean isArusKas, boolean isKompetisi) {
        if (isArusKas) {
            switch (col) {
                case 5: case 6: case 7: case 8: case 9: return Element.ALIGN_RIGHT;
                default: return Element.ALIGN_CENTER;
            }
        } else if (isKompetisi) {
            switch (col) {
                case 0: case 3: case 4: case 5: case 6: case 7: case 8: case 9: return Element.ALIGN_CENTER;
                default: return Element.ALIGN_LEFT;
            }
        }
        return Element.ALIGN_CENTER;
    }

    private static int getBodyAlign(int col, boolean isArusKas, boolean isKompetisi) {
        if (isArusKas) {
            switch (col) {
                case 5: case 6: case 7: case 8: case 9: return Element.ALIGN_RIGHT;
                default: return Element.ALIGN_LEFT;
            }
        } else if (isKompetisi) {
            switch (col) {
                case 0: case 3: case 4: case 5: case 6: case 7: case 8: case 9: return Element.ALIGN_CENTER;
                default: return Element.ALIGN_LEFT;
            }
        }
        return Element.ALIGN_LEFT;
    }

    private static boolean shouldNoWrap(int col, boolean isArusKas, boolean isKompetisi) {
        if (isArusKas) {
            return col == 3; // Jenis: MASUK/KELUAR tidak terpotong
        } else if (isKompetisi) {
            return col == 10; // Status Fase: LOLOS PLAYOFFS/ELIMINASI tidak terpotong
        }
        return false;
    }

    private static float[] computeColumnWidths(JTable table, TableModel model, int cols,
                                               boolean isArusKas, boolean isKompetisi) {
        float[] weights = new float[cols];
        if (isArusKas) {
            // Proporsi khusus untuk Laporan Arus Kas
            float[] arusKasWeights = {14f, 15f, 14f, 9f, 13f, 12f, 11f, 12f, 13f, 13f};
            for (int i = 0; i < Math.min(cols, arusKasWeights.length); i++) {
                weights[i] = arusKasWeights[i];
            }
        } else if (isKompetisi) {
            // Proporsi khusus untuk Laporan Kompetisi
            float[] kompetisiWeights = {7f, 20f, 9f, 7f, 7f, 7f, 10f, 10f, 9f, 7f, 14f};
            for (int i = 0; i < Math.min(cols, kompetisiWeights.length); i++) {
                weights[i] = kompetisiWeights[i];
            }
        } else {
            // Default: hitung dari panjang kolom
            for (int c = 0; c < cols; c++) {
                float w = model.getColumnName(c).length() * 2.0f;
                int sample = Math.min(table.getRowCount(), 15);
                for (int r = 0; r < sample; r++) {
                    Object v = table.getValueAt(r, c);
                    if (v != null) {
                        w = Math.max(w, String.valueOf(v).length() * 1.7f);
                    }
                }
                weights[c] = Math.max(w, 12f);
            }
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
        private int lastPageNumber = 0;
        private PdfTemplate totalTemplate;

        FooterPageEvent(int totalPages) {
            this.totalPages = totalPages;
        }

        @Override
        public void onOpenDocument(PdfWriter writer, Document document) {
            totalTemplate = writer.getDirectContent().createTemplate(50, 50);
        }

        @Override
        public void onEndPage(PdfWriter writer, Document document) {
            lastPageNumber = writer.getPageNumber();
            PdfContentByte cb = writer.getDirectContent();
            cb.saveState();

            float y = document.bottomMargin() - 14;
            // Garis tipis di atas footer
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
                String pageText = "Halaman " + lastPageNumber + " dari " + totalPages;
                cb.showTextAligned(PdfContentByte.ALIGN_RIGHT,
                        pageText,
                        document.right(), y - 10, 0);
                cb.endText();
            } catch (Exception ignored) {
            }

            cb.restoreState();
        }

        @Override
        public void onCloseDocument(PdfWriter writer, Document document) {
            if (totalTemplate != null) {
                totalTemplate.beginText();
                try {
                    totalTemplate.setFontAndSize(BaseFont.createFont(BaseFont.HELVETICA, BaseFont.WINANSI, BaseFont.NOT_EMBEDDED), 7);
                    totalTemplate.setColorFill(TEXT_MUTED);
                    totalTemplate.showText(String.valueOf(lastPageNumber));
                } catch (Exception ignored) {
                }
                totalTemplate.endText();
            }
        }
    }
}
