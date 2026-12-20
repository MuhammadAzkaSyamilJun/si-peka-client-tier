package com.sipeka.client.util;

import com.sipeka.client.view.AppMenu;

import javax.swing.Icon;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.util.function.Consumer;

/**
 * SRP: menggambar ikon vektor garis minimalis (18x18px, stroke 1.7f, anti-aliased)
 * bergaya Lucide/Feather Icons tanpa dependency eksternal.
 * Warna ikon otomatis mengikuti warna foreground komponen tombol pemanggilnya.
 */
public final class NavIcons {

    private static final int ICON_SIZE = 18;
    private static final float STROKE_WIDTH = 1.7f;

    private NavIcons() {
        // Utility class
    }

    /** Mengembalikan ikon vektor 18x18px yang sesuai untuk item {@link AppMenu}. */
    public static Icon forMenu(AppMenu menu) {
        return switch (menu) {
            case DASHBOARD -> create(NavIcons::drawDashboard);
            case USER -> create(NavIcons::drawUser);
            case MASTER -> create(NavIcons::drawDatabase);
            case KOMPETISI -> create(NavIcons::drawTrophy);
            case PENGATURAN -> create(NavIcons::drawSliders);
            case KAS -> create(NavIcons::drawWallet);
            case REPORT -> create(NavIcons::drawBarChart);
        };
    }

    /** Ikon vektor keluar/logout (18x18px). */
    public static Icon logout() {
        return create(NavIcons::drawLogout);
    }

    private static Icon create(Consumer<Graphics2D> painter) {
        return new VectorIcon(painter);
    }

    // ===== Gambar vektor masing-masing ikon (koordinat 0..18) =====

    /** Grid 4 kotak membulat (Dashboard). */
    private static void drawDashboard(Graphics2D g2) {
        g2.draw(new RoundRectangle2D.Float(2.0f, 2.0f, 5.6f, 5.6f, 1.8f, 1.8f));
        g2.draw(new RoundRectangle2D.Float(10.4f, 2.0f, 5.6f, 5.6f, 1.8f, 1.8f));
        g2.draw(new RoundRectangle2D.Float(2.0f, 10.4f, 5.6f, 5.6f, 1.8f, 1.8f));
        g2.draw(new RoundRectangle2D.Float(10.4f, 10.4f, 5.6f, 5.6f, 1.8f, 1.8f));
    }

    /** Siluet kepala & bahu orang (Manajemen User). */
    private static void drawUser(Graphics2D g2) {
        g2.draw(new Ellipse2D.Float(5.9f, 2.2f, 6.2f, 6.2f));
        Path2D.Float shoulders = new Path2D.Float();
        shoulders.moveTo(2.8f, 15.6f);
        shoulders.curveTo(2.8f, 12.6f, 5.2f, 11.2f, 9.0f, 11.2f);
        shoulders.curveTo(12.8f, 11.2f, 15.2f, 12.6f, 15.2f, 15.6f);
        g2.draw(shoulders);
    }

    /** Silinder database 3 tingkat (Master Data). */
    private static void drawDatabase(Graphics2D g2) {
        g2.draw(new Ellipse2D.Float(2.6f, 2.2f, 12.8f, 4.0f));
        g2.draw(new Line2D.Float(2.6f, 4.2f, 2.6f, 13.8f));
        g2.draw(new Line2D.Float(15.4f, 4.2f, 15.4f, 13.8f));
        g2.draw(new Arc2D.Float(2.6f, 7.0f, 12.8f, 4.0f, 180f, 180f, Arc2D.OPEN));
        g2.draw(new Arc2D.Float(2.6f, 11.8f, 12.8f, 4.0f, 180f, 180f, Arc2D.OPEN));
    }

    /** Piala turnamen dengan gagang & alas (Kompetisi). */
    private static void drawTrophy(Graphics2D g2) {
        Path2D.Float cup = new Path2D.Float();
        cup.moveTo(5.0f, 2.4f);
        cup.lineTo(13.0f, 2.4f);
        cup.lineTo(13.0f, 6.8f);
        cup.curveTo(13.0f, 9.5f, 11.2f, 10.8f, 9.0f, 10.8f);
        cup.curveTo(6.8f, 10.8f, 5.0f, 9.5f, 5.0f, 6.8f);
        cup.closePath();
        g2.draw(cup);

        Path2D.Float leftHandle = new Path2D.Float();
        leftHandle.moveTo(5.0f, 3.8f);
        leftHandle.curveTo(2.1f, 3.8f, 2.1f, 7.8f, 5.3f, 8.2f);
        g2.draw(leftHandle);

        Path2D.Float rightHandle = new Path2D.Float();
        rightHandle.moveTo(13.0f, 3.8f);
        rightHandle.curveTo(15.9f, 3.8f, 15.9f, 7.8f, 12.7f, 8.2f);
        g2.draw(rightHandle);

        g2.draw(new Line2D.Float(9.0f, 10.8f, 9.0f, 15.2f));
        g2.draw(new Line2D.Float(5.6f, 15.4f, 12.4f, 15.4f));
    }

    /** Sliders horizontal 3 baris dengan kenop bulat (Pengaturan). */
    private static void drawSliders(Graphics2D g2) {
        // Baris atas (kenop di kiri)
        g2.draw(new Line2D.Float(2.2f, 4.2f, 4.6f, 4.2f));
        g2.draw(new Ellipse2D.Float(4.6f, 2.5f, 3.4f, 3.4f));
        g2.draw(new Line2D.Float(8.0f, 4.2f, 15.8f, 4.2f));

        // Baris tengah (kenop di kanan)
        g2.draw(new Line2D.Float(2.2f, 9.0f, 10.0f, 9.0f));
        g2.draw(new Ellipse2D.Float(10.0f, 7.3f, 3.4f, 3.4f));
        g2.draw(new Line2D.Float(13.4f, 9.0f, 15.8f, 9.0f));

        // Baris bawah (kenop di tengah)
        g2.draw(new Line2D.Float(2.2f, 13.8f, 6.4f, 13.8f));
        g2.draw(new Ellipse2D.Float(6.4f, 12.1f, 3.4f, 3.4f));
        g2.draw(new Line2D.Float(9.8f, 13.8f, 15.8f, 13.8f));
    }

    /** Dompet dengan lipatan atas & pengait samping (Transaksi & Kas). */
    private static void drawWallet(Graphics2D g2) {
        g2.draw(new RoundRectangle2D.Float(2.2f, 4.6f, 13.6f, 10.8f, 2.8f, 2.8f));
        Path2D.Float topFold = new Path2D.Float();
        topFold.moveTo(3.6f, 4.6f);
        topFold.lineTo(12.6f, 2.3f);
        topFold.lineTo(14.0f, 4.6f);
        g2.draw(topFold);
        g2.draw(new RoundRectangle2D.Float(11.2f, 8.3f, 4.6f, 3.4f, 1.8f, 1.8f));
    }

    /** Sumbu grafik & 3 batang vertikal bertingkat (Report / Laporan). */
    private static void drawBarChart(Graphics2D g2) {
        Path2D.Float axes = new Path2D.Float();
        axes.moveTo(2.4f, 2.4f);
        axes.lineTo(2.4f, 15.4f);
        axes.lineTo(15.6f, 15.4f);
        g2.draw(axes);

        g2.draw(new Line2D.Float(6.2f, 15.2f, 6.2f, 10.4f));
        g2.draw(new Line2D.Float(10.0f, 15.2f, 10.0f, 6.8f));
        g2.draw(new Line2D.Float(13.8f, 15.2f, 13.8f, 4.2f));
    }

    /** Pintu keluar dengan panah ke kanan (Logout). */
    private static void drawLogout(Graphics2D g2) {
        Path2D.Float door = new Path2D.Float();
        door.moveTo(7.4f, 2.5f);
        door.lineTo(3.6f, 2.5f);
        door.curveTo(2.9f, 2.5f, 2.4f, 3.0f, 2.4f, 3.7f);
        door.lineTo(2.4f, 14.3f);
        door.curveTo(2.4f, 15.0f, 2.9f, 15.5f, 3.6f, 15.5f);
        door.lineTo(7.4f, 15.5f);
        g2.draw(door);

        g2.draw(new Line2D.Float(6.8f, 9.0f, 15.4f, 9.0f));
        Path2D.Float arrow = new Path2D.Float();
        arrow.moveTo(12.2f, 5.8f);
        arrow.lineTo(15.5f, 9.0f);
        arrow.lineTo(12.2f, 12.2f);
        g2.draw(arrow);
    }

    private static final class VectorIcon implements Icon {
        private final Consumer<Graphics2D> painter;

        VectorIcon(Consumer<Graphics2D> painter) {
            this.painter = painter;
        }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
                g2.translate(x, y);
                Color color = c != null && c.getForeground() != null ? c.getForeground() : UiTheme.SIDEBAR_MUTED;
                g2.setColor(color);
                g2.setStroke(new BasicStroke(STROKE_WIDTH, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                painter.accept(g2);
            } finally {
                g2.dispose();
            }
        }

        @Override
        public int getIconWidth() {
            return ICON_SIZE;
        }

        @Override
        public int getIconHeight() {
            return ICON_SIZE;
        }
    }
}
