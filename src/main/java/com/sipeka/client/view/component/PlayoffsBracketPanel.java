package com.sipeka.client.view.component;

import com.sipeka.client.model.Pertandingan;
import com.sipeka.client.util.UiTheme;

import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.geom.RoundRectangle2D;
import java.util.Locale;

/**
 * Panel bagan Playoffs Bracket bergaya MPL ID dengan garis penghubung ortogonal ({@link Graphics2D}):
 * memisahkan Upper Bracket (atas) dan Lower Bracket (bawah), lengkap dengan banner merah/gelap,
 * strip jam vertikal, monogram tim 2 huruf, highlight pemenang, dan titik simpul persimpangan.
 */
public class PlayoffsBracketPanel extends JPanel {
    private static final long serialVersionUID = 1L;

    private static final Color RED_ACCENT = new Color(0xD32F2F);
    private static final Color DARK_HEADER = new Color(0x1F2937);
    private static final Color STRIP_DARK = new Color(0x1E293B);
    private static final Color LINE_CONNECTOR = new Color(0x9CA3AF);
    private static final Color DIVIDER_COLOR = new Color(0xD1D5DB);
    private static final Color CARD_BG = Color.WHITE;
    private static final Color CARD_BORDER = new Color(0xE5E7EB);
    private static final Color TEXT_MUTED = new Color(0x6B7280);
    private static final Color TEXT_PLACEHOLDER = new Color(0x9CA3AF);
    private static final Color BADGE_SELESAI_BG = new Color(0xDCFCE7);
    private static final Color BADGE_SELESAI_FG = new Color(0x166534);
    private static final Color BADGE_LIVE_BG = new Color(0xFEE2E2);
    private static final Color BADGE_LIVE_FG = new Color(0xB91C1C);
    private static final Color BADGE_SCHEDULE_BG = new Color(0xDBEAFE);
    private static final Color BADGE_SCHEDULE_FG = new Color(0x1D4ED8);

    private static final Color[] MONOGRAM_PALETTE = {
            new Color(0xDBEAFE),
            new Color(0xFCE7F3),
            new Color(0xDCFCE7),
            new Color(0xFEF3C7),
            new Color(0xE0E7FF),
            new Color(0xFFEDD5)
    };
    private static final Color[] MONOGRAM_TEXT_PALETTE = {
            new Color(0x1D4ED8),
            new Color(0xBE185D),
            new Color(0x15803D),
            new Color(0xB45309),
            new Color(0x4338CA),
            new Color(0xC2410C)
    };

    private static final int PAD_X = 24;
    private static final int BANNER_Y = 14;
    private static final int BANNER_H = 38;
    private static final int CARD_W = 285;
    private static final int INFO_H = 20;
    private static final int BOX_H = 68;
    private static final int STRIP_W = 24;
    private static final int COL_GAP = 95;
    private static final int ROW_GAP = 28;
    private static final int SECTION_GAP = 34;

    private transient BracketData data;
    private String emptyMessage;

    public PlayoffsBracketPanel() {
        setBackground(Color.WHITE);
        setOpaque(true);
        setPreferredSize(new Dimension(760, 440));
    }

    public void setBracketData(BracketData data) {
        this.data = data;
        this.emptyMessage = null;
        setPreferredSize(new Dimension(760, 445));
        revalidate();
        repaint();
    }

    public void showEmptyMessage(String subtitle, String message) {
        this.data = new BracketData(subtitle, null, null, null, null, null);
        this.emptyMessage = message;
        setPreferredSize(new Dimension(640, 170));
        revalidate();
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            String subtitle = data != null && data.subtitle() != null ? data.subtitle() : "Playoffs Bracket • BO5";
            drawBanner(g2, subtitle);

            if (emptyMessage != null || data == null || !data.hasAnySlot()) {
                String msg = emptyMessage != null ? emptyMessage : "Belum ada pertandingan playoffs dari server.";
                g2.setFont(getFont().deriveFont(Font.PLAIN, 13f));
                g2.setColor(TEXT_MUTED);
                g2.drawString(msg, PAD_X, BANNER_Y + BANNER_H + 44);
                return;
            }

            int col1X = PAD_X;
            int col2X = col1X + CARD_W + COL_GAP;
            int midConnectorX = col1X + CARD_W + (COL_GAP / 2);

            // ===== BAGIAN ATAS: UPPER BRACKET =====
            int upperLabelY = BANNER_Y + BANNER_H + 22;
            drawSectionLabel(g2, "UPPER BRACKET", col1X, upperLabelY);

            int ubSf1Top = upperLabelY + 10;
            int ubSf2Top = ubSf1Top + INFO_H + BOX_H + ROW_GAP;
            int ubFinTop = (ubSf1Top + ubSf2Top) / 2;

            drawMatchCard(g2, col1X, ubSf1Top, data.ubSf1());
            drawMatchCard(g2, col1X, ubSf2Top, data.ubSf2());
            drawMatchCard(g2, col2X, ubFinTop, data.ubFin());

            int sf1MidY = ubSf1Top + INFO_H + (BOX_H / 2);
            int sf2MidY = ubSf2Top + INFO_H + (BOX_H / 2);
            int ubFinMidY = ubFinTop + INFO_H + (BOX_H / 2);
            drawMergeConnector(g2, col1X + CARD_W, sf1MidY, sf2MidY, midConnectorX, col2X, ubFinMidY);

            // ===== GARIS PEMISAH HORIZONTAL =====
            int dividerY = ubSf2Top + INFO_H + BOX_H + (SECTION_GAP / 2) + 4;
            g2.setColor(DIVIDER_COLOR);
            g2.setStroke(new BasicStroke(1f));
            g2.drawLine(PAD_X, dividerY, Math.max(getWidth() - PAD_X, col2X + CARD_W), dividerY);

            // ===== BAGIAN BAWAH: LOWER BRACKET =====
            int lowerLabelY = dividerY + 24;
            drawSectionLabel(g2, "LOWER BRACKET", col1X, lowerLabelY);

            int lbTop = lowerLabelY + 10;
            drawMatchCard(g2, col1X, lbTop, data.lbR1());
            drawMatchCard(g2, col2X, lbTop, data.lbFin());

            int lbMidY = lbTop + INFO_H + (BOX_H / 2);
            drawStraightConnector(g2, col1X + CARD_W, lbMidY, midConnectorX, col2X, lbMidY);
        } finally {
            g2.dispose();
        }
    }

    private void drawBanner(Graphics2D g2, String subtitle) {
        Font bannerFont = getFont().deriveFont(Font.BOLD, 19f);
        g2.setFont(bannerFont);
        FontMetrics fm = g2.getFontMetrics();

        String leftText = "PLAYOFFS";
        String rightText = "BRACKET";
        int redW = fm.stringWidth(leftText) + 28;
        int redX = PAD_X;
        int redY = BANNER_Y;

        g2.setColor(RED_ACCENT);
        g2.fillRoundRect(redX, redY, redW, BANNER_H, 6, 6);

        g2.setColor(Color.WHITE);
        int textBaseline = redY + ((BANNER_H - fm.getHeight()) / 2) + fm.getAscent();
        g2.drawString(leftText, redX + 14, textBaseline);

        int rightX = redX + redW + 10;
        g2.setColor(DARK_HEADER);
        g2.drawString(rightText, rightX, textBaseline);

        int subX = rightX + fm.stringWidth(rightText) + 18;
        g2.setFont(getFont().deriveFont(Font.PLAIN, 12.5f));
        g2.setColor(TEXT_MUTED);
        FontMetrics subFm = g2.getFontMetrics();
        int subBaseline = redY + ((BANNER_H - subFm.getHeight()) / 2) + subFm.getAscent();
        g2.drawString(subtitle, subX, subBaseline);
    }

    private void drawSectionLabel(Graphics2D g2, String label, int x, int y) {
        g2.setFont(getFont().deriveFont(Font.BOLD, 11f));
        g2.setColor(TEXT_MUTED);
        g2.drawString(label, x, y);
    }

    private void drawMergeConnector(Graphics2D g2, int startX, int y1, int y2, int midX, int endX, int targetY) {
        g2.setColor(LINE_CONNECTOR);
        g2.setStroke(new BasicStroke(1.5f));

        g2.drawLine(startX, y1, midX, y1);
        g2.drawLine(startX, y2, midX, y2);
        g2.drawLine(midX, y1, midX, y2);
        g2.drawLine(midX, targetY, endX, targetY);

        drawJunctionDot(g2, midX, targetY);
    }

    private void drawStraightConnector(Graphics2D g2, int startX, int startY, int midX, int endX, int endY) {
        g2.setColor(LINE_CONNECTOR);
        g2.setStroke(new BasicStroke(1.5f));

        g2.drawLine(startX, startY, midX, startY);
        g2.drawLine(midX, startY, midX, endY);
        g2.drawLine(midX, endY, endX, endY);

        drawJunctionDot(g2, midX, endY);
    }

    private static void drawJunctionDot(Graphics2D g2, int cx, int cy) {
        g2.setColor(DARK_HEADER);
        g2.fillRect(cx - 2, cy - 2, 5, 5);
    }

    private void drawMatchCard(Graphics2D g2, int x, int y, MatchSlot slot) {
        if (slot == null) {
            return;
        }
        // 1. Info bar kecil di atas kartu
        g2.setFont(getFont().deriveFont(Font.BOLD, 10.5f));
        g2.setColor(TEXT_MUTED);
        String headerLeft = slot.label() + " • BO" + (slot.bestOf() > 0 ? slot.bestOf() : 5);
        g2.drawString(headerLeft, x + 2, y + 14);

        drawStatusBadge(g2, x + CARD_W, y + 2, slot.status());

        // 2. Kotak kartu match
        int boxY = y + INFO_H;
        RoundRectangle2D cardShape = new RoundRectangle2D.Double(x, boxY, CARD_W, BOX_H, 8, 8);
        g2.setColor(CARD_BG);
        g2.fill(cardShape);

        // Strip vertikal gelap di sisi kiri kartu
        java.awt.Shape oldClip = g2.getClip();
        g2.setClip(cardShape);
        g2.setColor(statusStripColor(slot.status()));
        g2.fillRect(x, boxY, STRIP_W, BOX_H);
        drawVerticalStripLabel(g2, x, boxY, STRIP_W, BOX_H, slot.timeLabel());
        g2.setClip(oldClip);

        g2.setColor(CARD_BORDER);
        g2.setStroke(new BasicStroke(1f));
        g2.draw(cardShape);

        // Garis horizontal pemisah Tim A & Tim B
        int rowH = BOX_H / 2;
        int midY = boxY + rowH;
        g2.setColor(CARD_BORDER);
        g2.drawLine(x + STRIP_W, midY, x + CARD_W, midY);

        boolean finished = Pertandingan.STATUS_SELESAI.equalsIgnoreCase(slot.status());
        boolean winnerA = finished && slot.skorA() > slot.skorB();
        boolean winnerB = finished && slot.skorB() > slot.skorA();

        drawTeamRow(g2, x + STRIP_W, boxY, CARD_W - STRIP_W, rowH,
                slot.teamA(), slot.scoreTextA(), winnerA, finished && !winnerA);
        drawTeamRow(g2, x + STRIP_W, midY, CARD_W - STRIP_W, rowH,
                slot.teamB(), slot.scoreTextB(), winnerB, finished && !winnerB);
    }

    private void drawStatusBadge(Graphics2D g2, int rightEdge, int topY, String status) {
        String normalized = status != null ? status.toUpperCase(Locale.ROOT) : Pertandingan.STATUS_TERJADWAL;
        Color bg;
        Color fg;
        switch (normalized) {
            case Pertandingan.STATUS_SELESAI -> {
                bg = BADGE_SELESAI_BG;
                fg = BADGE_SELESAI_FG;
            }
            case Pertandingan.STATUS_LIVE -> {
                bg = BADGE_LIVE_BG;
                fg = BADGE_LIVE_FG;
            }
            default -> {
                bg = BADGE_SCHEDULE_BG;
                fg = BADGE_SCHEDULE_FG;
            }
        }
        g2.setFont(getFont().deriveFont(Font.BOLD, 9.5f));
        FontMetrics fm = g2.getFontMetrics();
        int badgeW = fm.stringWidth(normalized) + 12;
        int badgeH = 15;
        int badgeX = rightEdge - badgeW;

        g2.setColor(bg);
        g2.fillRoundRect(badgeX, topY, badgeW, badgeH, 6, 6);
        g2.setColor(fg);
        g2.drawString(normalized, badgeX + 6, topY + 11);
    }

    private void drawVerticalStripLabel(Graphics2D g2, int x, int y, int w, int h, String label) {
        String text = label != null && !label.isBlank() ? label : "--:--";
        AffineTransform saved = g2.getTransform();
        g2.setFont(getFont().deriveFont(Font.BOLD, 9.5f));
        g2.setColor(Color.WHITE);
        FontMetrics fm = g2.getFontMetrics();
        int centerX = x + (w / 2);
        int centerY = y + (h / 2);
        g2.rotate(-Math.PI / 2.0, centerX, centerY);
        g2.drawString(text, centerX - (fm.stringWidth(text) / 2), centerY + (fm.getAscent() / 2) - 1);
        g2.setTransform(saved);
    }

    private void drawTeamRow(Graphics2D g2, int x, int y, int w, int h,
                             String teamName, String scoreText, boolean isWinner, boolean isLoser) {
        boolean placeholder = isPlaceholder(teamName);
        String displayName = teamName != null && !teamName.isBlank() ? teamName : "TBD";

        // Kotak monogram 2 huruf
        int monoSize = 22;
        int monoX = x + 8;
        int monoY = y + ((h - monoSize) / 2);
        int paletteIdx = Math.abs(displayName.hashCode()) % MONOGRAM_PALETTE.length;

        g2.setColor(placeholder ? new Color(0xF3F4F6) : MONOGRAM_PALETTE[paletteIdx]);
        g2.fillRoundRect(monoX, monoY, monoSize, monoSize, 6, 6);

        String initials = placeholder ? "?" : buildInitials(displayName);
        g2.setFont(getFont().deriveFont(Font.BOLD, 9.5f));
        g2.setColor(placeholder ? TEXT_PLACEHOLDER : MONOGRAM_TEXT_PALETTE[paletteIdx]);
        FontMetrics mFm = g2.getFontMetrics();
        g2.drawString(initials,
                monoX + ((monoSize - mFm.stringWidth(initials)) / 2),
                monoY + ((monoSize - mFm.getHeight()) / 2) + mFm.getAscent());

        // Skor di sisi kanan
        g2.setFont(getFont().deriveFont(isWinner ? Font.BOLD : Font.PLAIN, 13f));
        FontMetrics sFm = g2.getFontMetrics();
        String score = scoreText != null ? scoreText : "-";
        int scoreW = sFm.stringWidth(score);
        int scoreX = x + w - 12 - scoreW;
        int textBaseline = y + ((h - sFm.getHeight()) / 2) + sFm.getAscent();

        g2.setColor(isWinner ? DARK_HEADER : (isLoser || placeholder ? TEXT_MUTED : DARK_HEADER));
        g2.drawString(score, scoreX, textBaseline);

        // Nama tim (truncate halus bila sangat panjang)
        int nameX = monoX + monoSize + 8;
        int maxNameW = Math.max(40, scoreX - nameX - 8);
        Font nameFont = placeholder
                ? getFont().deriveFont(Font.ITALIC, 11.5f)
                : getFont().deriveFont(isWinner || !isLoser ? Font.BOLD : Font.PLAIN, 12f);
        g2.setFont(nameFont);
        FontMetrics nFm = g2.getFontMetrics();
        g2.setColor(placeholder ? TEXT_PLACEHOLDER : (isLoser ? TEXT_MUTED : UiTheme.TEXT_DARK));

        String clipped = clipText(displayName, nFm, maxNameW);
        int nameBaseline = y + ((h - nFm.getHeight()) / 2) + nFm.getAscent();
        g2.drawString(clipped, nameX, nameBaseline);
    }

    private static Color statusStripColor(String status) {
        if (Pertandingan.STATUS_LIVE.equalsIgnoreCase(status)) {
            return RED_ACCENT;
        }
        if (Pertandingan.STATUS_SELESAI.equalsIgnoreCase(status)) {
            return new Color(0x166534);
        }
        return STRIP_DARK;
    }

    private static boolean isPlaceholder(String name) {
        if (name == null || name.isBlank() || "-".equals(name.trim())) {
            return true;
        }
        String upper = name.trim().toUpperCase(Locale.ROOT);
        return "TBD".equals(upper) || upper.startsWith("WINNER ") || upper.startsWith("LOSER ");
    }

    private static String buildInitials(String name) {
        String[] parts = name.trim().split("\\s+");
        if (parts.length >= 2) {
            return (parts[0].substring(0, 1) + parts[1].substring(0, 1)).toUpperCase(Locale.ROOT);
        }
        String clean = parts[0].replaceAll("[^A-Za-z0-9]", "");
        if (clean.length() >= 2) {
            return clean.substring(0, 2).toUpperCase(Locale.ROOT);
        }
        return clean.isEmpty() ? "TM" : clean.toUpperCase(Locale.ROOT);
    }

    private static String clipText(String text, FontMetrics fm, int maxWidth) {
        if (fm.stringWidth(text) <= maxWidth) {
            return text;
        }
        String ellipsis = "...";
        int limit = maxWidth - fm.stringWidth(ellipsis);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (fm.stringWidth(sb.toString() + c) > limit) {
                break;
            }
            sb.append(c);
        }
        return sb + ellipsis;
    }

    public record MatchSlot(
            String label,
            String timeLabel,
            int bestOf,
            String status,
            String teamA,
            String teamB,
            int skorA,
            int skorB,
            String scoreTextA,
            String scoreTextB) {
    }

    public record BracketData(
            String subtitle,
            MatchSlot ubSf1,
            MatchSlot ubSf2,
            MatchSlot ubFin,
            MatchSlot lbR1,
            MatchSlot lbFin) {
        public boolean hasAnySlot() {
            return ubSf1 != null || ubSf2 != null || ubFin != null || lbR1 != null || lbFin != null;
        }
    }
}
