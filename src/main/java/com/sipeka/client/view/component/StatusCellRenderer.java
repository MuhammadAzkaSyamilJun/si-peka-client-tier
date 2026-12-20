package com.sipeka.client.view.component;

import com.sipeka.client.util.UiTheme;

import javax.swing.BorderFactory;
import javax.swing.JTable;
import javax.swing.border.Border;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.Color;
import java.awt.Component;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.Locale;

/**
 * Renderer kolom status bergaya SaaS pill badge (LUNAS/BELUM_LUNAS, AKTIF/NONAKTIF, INTI/CADANGAN, dll).
 */
public class StatusCellRenderer extends DefaultTableCellRenderer {
    private static final long serialVersionUID = 1L;
    private static final Border CELL_PADDING = BorderFactory.createEmptyBorder(0, 12, 0, 12);

    private record BadgePalette(Color fg, Color bg, Color border) {
    }

    private transient BadgePalette palette;
    private String rawText = "";

    @Override
    public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                   boolean hasFocus, int row, int column) {
        super.getTableCellRendererComponent(table, "", isSelected, false, row, column);
        setBorder(CELL_PADDING);
        rawText = value == null ? "" : String.valueOf(value).trim();
        palette = rawText.isEmpty() || "-".equals(rawText) ? null : resolvePalette(rawText);
        setFont(UiTheme.FONT_SMALL_BOLD);
        if (isSelected || ModernCellRenderer.isHoveredRow(table, row)) {
            setBackground(UiTheme.ACCENT_TINT);
        } else {
            setBackground(UiTheme.CARD_BG);
        }
        return this;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (rawText.isEmpty()) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_LCD_HRGB);
            g2.setFont(getFont());
            FontMetrics fm = g2.getFontMetrics();

            if (palette == null) {
                g2.setColor(UiTheme.TEXT_MUTED);
                int textY = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
                g2.drawString(rawText, 12, textY);
                return;
            }

            int padX = 10;
            int pillH = 22;
            int textW = fm.stringWidth(rawText);
            int pillW = Math.min(textW + padX * 2, Math.max(24, getWidth() - 16));
            int pillX = 12;
            int pillY = (getHeight() - pillH) / 2;

            g2.setColor(palette.bg());
            g2.fillRoundRect(pillX, pillY, pillW, pillH, pillH, pillH);
            g2.setColor(palette.border());
            g2.drawRoundRect(pillX, pillY, pillW - 1, pillH - 1, pillH, pillH);

            g2.setColor(palette.fg());
            int textX = pillX + Math.max(6, (pillW - textW) / 2);
            int textY = pillY + (pillH - fm.getHeight()) / 2 + fm.getAscent();
            g2.drawString(rawText, textX, textY);
        } finally {
            g2.dispose();
        }
    }

    private static BadgePalette resolvePalette(String value) {
        String text = value.toUpperCase(Locale.ROOT);
        if (text.startsWith("BELUM_MULAI") || text.startsWith("CADANGAN") || text.startsWith("PENDING")
                || text.startsWith("MENUNGGU")) {
            return new BadgePalette(UiTheme.WARNING_HOVER, UiTheme.WARNING_BG, UiTheme.WARNING_BORDER);
        }
        if (text.startsWith("BELUM") || text.startsWith("NONAKTIF") || text.startsWith("FALSE")
                || text.startsWith("DITOLAK") || "LIVE".equals(text)) {
            return new BadgePalette(UiTheme.DANGER, UiTheme.DANGER_BG, UiTheme.DANGER_BORDER);
        }
        if (text.startsWith("INTI") || "BERLANGSUNG".equals(text) || "TERJADWAL".equals(text)) {
            return new BadgePalette(UiTheme.ACCENT, UiTheme.ACCENT_TINT, UiTheme.ACCENT_BORDER);
        }
        return new BadgePalette(UiTheme.SUCCESS, UiTheme.SUCCESS_BG, UiTheme.SUCCESS_BORDER);
    }
}
