package com.sipeka.client.util;

import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;

import javax.swing.*;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableModel;
import java.awt.*;
import java.io.FileOutputStream;

public final class PdfExporter {

    private PdfExporter() {
    }

    public static void exportTable(Component parent, JTable table, String title) {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Simpan Laporan PDF");
        chooser.setSelectedFile(new java.io.File(sanitizeFileName(title) + ".pdf"));
        int result = chooser.showSaveDialog(parent);
        if (result != JFileChooser.APPROVE_OPTION) {
            return;
        }
        java.io.File file = chooser.getSelectedFile();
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

    public static void export(JTable table, String title, java.io.File file) throws Exception {
        Document document = new Document(PageSize.A4.rotate(), 36, 36, 54, 36);
        PdfWriter.getInstance(document, new FileOutputStream(file));
        document.open();

        Font titleFont = new Font(Font.HELVETICA, 16, Font.BOLD);
        Paragraph pTitle = new Paragraph(title, titleFont);
        pTitle.setAlignment(Element.ALIGN_CENTER);
        pTitle.setSpacingAfter(20);
        document.add(pTitle);

        TableModel model = table.getModel();
        int cols = model.getColumnCount();
        PdfPTable pdfTable = new PdfPTable(cols);
        pdfTable.setWidthPercentage(100);
        pdfTable.setSpacingBefore(10);

        Font headerFont = new Font(Font.HELVETICA, 10, Font.BOLD);
        Color headerBg = new Color(230, 230, 230);
        for (int c = 0; c < cols; c++) {
            PdfPCell cell = new PdfPCell(new Phrase(model.getColumnName(c), headerFont));
            cell.setBackgroundColor(headerBg);
            cell.setHorizontalAlignment(Element.ALIGN_CENTER);
            cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
            cell.setPadding(5);
            pdfTable.addCell(cell);
        }

        Font bodyFont = new Font(Font.HELVETICA, 9, Font.NORMAL);
        Color zebraBg = new Color(245, 245, 245);
        for (int r = 0; r < table.getRowCount(); r++) {
            for (int c = 0; c < cols; c++) {
                Object val = table.getValueAt(r, c);
                PdfPCell cell = new PdfPCell(new Phrase(val == null ? "" : String.valueOf(val), bodyFont));
                cell.setPadding(4);
                if (r % 2 == 1) {
                    cell.setBackgroundColor(zebraBg);
                }
                Class<?> colClass = model.getColumnClass(c);
                if (Number.class.isAssignableFrom(colClass)) {
                    cell.setHorizontalAlignment(Element.ALIGN_RIGHT);
                } else {
                    cell.setHorizontalAlignment(Element.ALIGN_LEFT);
                }
                pdfTable.addCell(cell);
            }
        }

        document.add(pdfTable);
        document.close();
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
}
