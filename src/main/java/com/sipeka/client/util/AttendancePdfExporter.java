package com.sipeka.client.util;

import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.BaseFont;
import com.lowagie.text.pdf.ColumnText;
import com.lowagie.text.pdf.PdfContentByte;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPCellEvent;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfPageEventHelper;
import com.lowagie.text.pdf.PdfTemplate;
import com.lowagie.text.pdf.PdfWriter;

import java.awt.Color;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/**
 * Utilitas ekspor PDF daftar hadir (absensi) peserta turnamen SI-PEKA yang siap cetak.
 */
public final class AttendancePdfExporter {

    private static final String HEADER_TITLE = "DAFTAR HADIR PESERTA TURNAMEN SI-PEKA";
    private static final DateTimeFormatter PRINT_DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd MMMM yyyy, HH:mm", Locale.forLanguageTag("id-ID"));

    private static final Color NAVY_HEADER = new Color(15, 23, 42);
    private static final Color BLUE_ACCENT = new Color(37, 99, 235);
    private static final Color ZEBRA_EVEN = new Color(248, 250, 252);
    private static final Color ROW_BORDER = new Color(226, 232, 240);
    private static final Color TAG_BG = new Color(224, 242, 254);
    private static final Color TAG_BORDER = new Color(186, 230, 253);
    private static final Color TAG_TEXT = new Color(3, 105, 161);
    private static final Color FOOTER_MUTED = new Color(100, 116, 139);

    private AttendancePdfExporter() {
    }

    /**
     * Mengekspor tabel absensi ke file PDF (A4 Landscape) lengkap dengan aksen judul,
     * filter aktif, header tabel berulang, badge Tag, penomoran halaman, dan ruang tanda tangan.
     */
    public static void export(Path targetPath,
                              String subtitle,
                              String filterInfo,
                              String[] headers,
                              float[] columnWidths,
                              List<String[]> rows) throws IOException, DocumentException {
        Document document = new Document(PageSize.A4.rotate(), 32, 32, 28, 42);
        try (OutputStream out = Files.newOutputStream(targetPath)) {
            PdfWriter writer = PdfWriter.getInstance(document, out);
            writer.setPageEvent(new PageNumberFooterEvent());
            document.open();

            Font titleFont = new Font(Font.HELVETICA, 15, Font.BOLD, NAVY_HEADER);
            Font subtitleFont = new Font(Font.HELVETICA, 10, Font.BOLD, new Color(51, 65, 85));
            Font metaFont = new Font(Font.HELVETICA, 8.5f, Font.NORMAL, new Color(71, 85, 105));
            Font headerFont = new Font(Font.HELVETICA, 8.5f, Font.BOLD, Color.WHITE);
            Font bodyFont = new Font(Font.HELVETICA, 9, Font.NORMAL, NAVY_HEADER);
            Font tagFont = new Font(Font.HELVETICA, 8.5f, Font.BOLD, TAG_TEXT);
            Font footerFont = new Font(Font.HELVETICA, 9, Font.BOLD, NAVY_HEADER);

            String printedAt = LocalDateTime.now().format(PRINT_DATE_FORMAT);

            // Header judul laporan dengan aksen garis vertikal biru di sebelah kiri
            PdfPTable titleBlock = new PdfPTable(2);
            titleBlock.setWidthPercentage(100);
            titleBlock.setWidths(new float[]{0.8f, 99.2f});
            titleBlock.setSpacingAfter(8);

            PdfPCell accentBar = new PdfPCell(new Phrase(""));
            accentBar.setBackgroundColor(BLUE_ACCENT);
            accentBar.setBorder(PdfPCell.NO_BORDER);
            titleBlock.addCell(accentBar);

            PdfPCell titleContent = new PdfPCell();
            titleContent.setBorder(PdfPCell.NO_BORDER);
            titleContent.setPaddingLeft(10);
            titleContent.setPaddingTop(2);
            titleContent.setPaddingBottom(2);

            Paragraph pTitle = new Paragraph(HEADER_TITLE, titleFont);
            pTitle.setSpacingAfter(2);
            titleContent.addElement(pTitle);

            String subLine = (subtitle != null && !subtitle.isBlank() ? subtitle + "  •  " : "")
                    + "Tanggal Cetak: " + printedAt + "  •  Total Data: " + rows.size();
            Paragraph pSub = new Paragraph(subLine, metaFont);
            titleContent.addElement(pSub);
            titleBlock.addCell(titleContent);
            document.add(titleBlock);

            // Kotak informasi filter aktif
            Font filterFont = new Font(Font.HELVETICA, 9, Font.BOLD, NAVY_HEADER);
            PdfPTable metaTable = new PdfPTable(1);
            metaTable.setWidthPercentage(100);
            metaTable.setSpacingAfter(10);

            PdfPCell filterCell = new PdfPCell(new Phrase(filterInfo, filterFont));
            filterCell.setBackgroundColor(new Color(241, 245, 249));
            filterCell.setBorderColor(new Color(203, 213, 225));
            filterCell.setBorderWidth(0.75f);
            filterCell.setPadding(6);
            filterCell.setVerticalAlignment(Element.ALIGN_MIDDLE);
            metaTable.addCell(filterCell);
            document.add(metaTable);

            // Tabel data dengan header navy & lebar kolom terkunci proporsional
            PdfPTable pdfTable = new PdfPTable(headers.length);
            pdfTable.setWidthPercentage(100);
            pdfTable.setWidths(columnWidths);
            pdfTable.setHeaderRows(1);

            for (int c = 0; c < headers.length; c++) {
                String headerLabel = headers[c] == null ? "" : headers[c].toUpperCase(Locale.ROOT);
                PdfPCell cell = new PdfPCell(new Phrase(headerLabel, headerFont));
                cell.setBackgroundColor(NAVY_HEADER);
                cell.setBorderWidthTop(0);
                cell.setBorderWidthLeft(0);
                cell.setBorderWidthRight(0);
                cell.setBorderColorBottom(BLUE_ACCENT);
                cell.setBorderWidthBottom(2f);
                boolean centered = isNoColumn(headers[c]) || isTagColumn(headers[c]) || c == headers.length - 1;
                cell.setHorizontalAlignment(centered ? Element.ALIGN_CENTER : Element.ALIGN_LEFT);
                cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
                cell.setPaddingTop(7);
                cell.setPaddingBottom(7);
                cell.setPaddingLeft(isNoColumn(headers[c]) ? 3 : 6);
                cell.setPaddingRight(isNoColumn(headers[c]) ? 3 : 6);
                pdfTable.addCell(cell);
            }

            TagBadgeCellEvent tagBadgeEvent = new TagBadgeCellEvent();
            for (int r = 0; r < rows.size(); r++) {
                String[] row = rows.get(r);
                Color rowBg = (r % 2 == 0) ? ZEBRA_EVEN : Color.WHITE;
                for (int c = 0; c < headers.length; c++) {
                    String colName = headers[c];
                    String val = c < row.length && row[c] != null ? row[c] : "";
                    boolean isNo = isNoColumn(colName);
                    boolean isTag = isTagColumn(colName);
                    boolean isKontak = isKontakColumn(colName);

                    PdfPCell cell = new PdfPCell(new Phrase(val, isTag ? tagFont : bodyFont));
                    cell.setBackgroundColor(rowBg);
                    cell.setBorderWidthTop(0);
                    cell.setBorderWidthLeft(0);
                    cell.setBorderWidthRight(0);
                    cell.setBorderColorBottom(ROW_BORDER);
                    cell.setBorderWidthBottom(0.6f);
                    cell.setMinimumHeight(24f);
                    cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
                    cell.setPaddingTop(5);
                    cell.setPaddingBottom(5);
                    cell.setPaddingLeft(isNo ? 3 : 6);
                    cell.setPaddingRight(isNo ? 3 : 6);

                    if (isNo || isTag) {
                        cell.setHorizontalAlignment(Element.ALIGN_CENTER);
                    } else {
                        cell.setHorizontalAlignment(Element.ALIGN_LEFT);
                    }
                    if (isNo || isKontak) {
                        cell.setNoWrap(true);
                    }
                    if (isTag && !val.isBlank()) {
                        cell.setCellEvent(tagBadgeEvent);
                    }
                    pdfTable.addCell(cell);
                }
            }
            document.add(pdfTable);

            // Footer ringkasan & ruang tanda tangan Panitia Registrasi
            PdfPTable footerTable = new PdfPTable(2);
            footerTable.setWidthPercentage(100);
            footerTable.setWidths(new float[]{60f, 40f});
            footerTable.setSpacingBefore(14);

            PdfPCell totalCell = new PdfPCell(new Phrase("Total Data Tercetak: " + rows.size() + " baris", footerFont));
            totalCell.setBorder(PdfPCell.NO_BORDER);
            totalCell.setVerticalAlignment(Element.ALIGN_TOP);
            footerTable.addCell(totalCell);

            Paragraph signBlock = new Paragraph();
            signBlock.setAlignment(Element.ALIGN_CENTER);
            signBlock.add(new Phrase("Panitia Registrasi,\n\n\n\n", subtitleFont));
            signBlock.add(new Phrase("( ........................................ )", footerFont));
            PdfPCell signCell = new PdfPCell(signBlock);
            signCell.setBorder(PdfPCell.NO_BORDER);
            signCell.setHorizontalAlignment(Element.ALIGN_CENTER);
            footerTable.addCell(signCell);

            document.add(footerTable);
            document.close();
        }
    }

    private static boolean isNoColumn(String header) {
        return header != null && "No".equalsIgnoreCase(header.trim());
    }

    private static boolean isTagColumn(String header) {
        return header != null && "Tag".equalsIgnoreCase(header.trim());
    }

    private static boolean isKontakColumn(String header) {
        return header != null && "Kontak".equalsIgnoreCase(header.trim());
    }

    private static final class TagBadgeCellEvent implements PdfPCellEvent {
        @Override
        public void cellLayout(PdfPCell cell, Rectangle position, PdfContentByte[] canvases) {
            PdfContentByte bgCanvas = canvases[PdfPTable.BACKGROUNDCANVAS];
            float padX = 6f;
            float padY = 4f;
            float x = position.getLeft() + padX;
            float y = position.getBottom() + padY;
            float w = Math.max(12f, position.getWidth() - padX * 2);
            float h = Math.max(10f, position.getHeight() - padY * 2);
            bgCanvas.saveState();
            bgCanvas.setColorFill(TAG_BG);
            bgCanvas.setColorStroke(TAG_BORDER);
            bgCanvas.setLineWidth(0.75f);
            bgCanvas.roundRectangle(x, y, w, h, 4f);
            bgCanvas.fillStroke();
            bgCanvas.restoreState();
        }
    }

    private static final class PageNumberFooterEvent extends PdfPageEventHelper {
        private PdfTemplate totalTemplate;
        private BaseFont baseFont;

        @Override
        public void onOpenDocument(PdfWriter writer, Document document) {
            totalTemplate = writer.getDirectContent().createTemplate(28, 12);
            try {
                baseFont = BaseFont.createFont(BaseFont.HELVETICA, BaseFont.CP1252, BaseFont.NOT_EMBEDDED);
            } catch (DocumentException | IOException e) {
                throw new IllegalStateException("Gagal inisialisasi font footer PDF", e);
            }
        }

        @Override
        public void onEndPage(PdfWriter writer, Document document) {
            PdfContentByte cb = writer.getDirectContent();
            String label = "Halaman " + writer.getPageNumber() + " dari ";
            float fontSize = 8.5f;
            float textWidth = baseFont.getWidthPoint(label, fontSize);
            float totalWidth = baseFont.getWidthPoint("99", fontSize);
            float y = document.bottom() - 18f;
            float x = document.right() - textWidth - totalWidth;

            cb.saveState();
            cb.beginText();
            cb.setFontAndSize(baseFont, fontSize);
            cb.setColorFill(FOOTER_MUTED);
            cb.setTextMatrix(x, y);
            cb.showText(label);
            cb.endText();
            cb.addTemplate(totalTemplate, x + textWidth, y);
            cb.restoreState();
        }

        @Override
        public void onCloseDocument(PdfWriter writer, Document document) {
            Font font = new Font(baseFont, 8.5f, Font.NORMAL, FOOTER_MUTED);
            ColumnText.showTextAligned(
                    totalTemplate,
                    Element.ALIGN_LEFT,
                    new Phrase(String.valueOf(writer.getPageNumber() - 1), font),
                    0, 0, 0);
        }
    }
}
