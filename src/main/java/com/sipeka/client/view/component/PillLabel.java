package com.sipeka.client.view.component;

import com.sipeka.client.util.UiTheme;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.SwingConstants;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/**
 * Komponen badge berbentuk pill/rounded kotak dengan anti-aliasing halus
 * untuk indikator koneksi, avatar inisial, dan status read-only.
 */
public class PillLabel extends JLabel {
    private static final long serialVersionUID = 1L;

    private Color pillBackground = UiTheme.SURFACE_MUTED;
    private Color pillBorder = UiTheme.BORDER;
    private int arc = 999;

    public PillLabel(String text) {
        this(text, SwingConstants.CENTER, 5, 12);
    }

    public PillLabel(String text, int horizontalAlignment, int padY, int padX) {
        super(text, horizontalAlignment);
        setOpaque(false);
        setFont(UiTheme.FONT_SMALL_BOLD);
        setForeground(UiTheme.TEXT_SUBTLE);
        setBorder(BorderFactory.createEmptyBorder(padY, padX, padY, padX));
    }

    public void configure(String text, Color fg, Color bg, Color borderColor) {
        setText(text);
        setForeground(fg);
        this.pillBackground = bg;
        this.pillBorder = borderColor;
        repaint();
    }

    public void setArc(int arc) {
        this.arc = arc;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int radius = Math.min(arc, getHeight());
            if (pillBackground != null) {
                g2.setColor(pillBackground);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), radius, radius);
            }
            if (pillBorder != null) {
                g2.setColor(pillBorder);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);
            }
        } finally {
            g2.dispose();
        }
        super.paintComponent(g);
    }
}
