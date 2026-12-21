package com.sipeka.client.view.component;

import com.formdev.flatlaf.FlatClientProperties;
import com.sipeka.client.model.Identifiable;
import com.sipeka.client.util.UiTheme;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.LayoutManager;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;

/**
 * SRP: factory komponen Swing dengan gaya SaaS modern seragam (DRY) berbasis FlatLaf.
 */
public final class UiFactory {

    /** Client property pada JTable untuk menyimpan indeks baris yang sedang di-hover kursor. */
    public static final String CLIENT_PROP_HOVER_ROW = "sipeka.hoverRow";

    private static final String CARD_STYLE = "arc: 14; border: 1,1,1,1,#E2E8F0,1,14";

    private static final String PRIMARY_BTN_STYLE =
            "arc: 10; background: #2563EB; foreground: #FFFFFF; "
                    + "hoverBackground: #1D4ED8; pressedBackground: #1E40AF; "
                    + "disabledBackground: #E2E8F0; disabledText: #94A3B8; "
                    + "borderWidth: 0; focusWidth: 0; font: bold; margin: 7,16,7,16";

    private static final String WARNING_BTN_STYLE =
            "arc: 10; background: #FFFBEB; foreground: #B45309; "
                    + "hoverBackground: #FEF3C7; pressedBackground: #FDE68A; "
                    + "borderColor: #FCD34D; disabledBackground: #F8FAFC; "
                    + "disabledText: #CBD5E1; disabledBorderColor: #E2E8F0; "
                    + "borderWidth: 1; focusWidth: 0; font: bold; margin: 7,16,7,16";

    private static final String DANGER_BTN_STYLE =
            "arc: 10; background: #FEF2F2; foreground: #DC2626; "
                    + "hoverBackground: #FEE2E2; pressedBackground: #FECACA; "
                    + "borderColor: #FECACA; disabledBackground: #F8FAFC; "
                    + "disabledText: #CBD5E1; disabledBorderColor: #E2E8F0; "
                    + "borderWidth: 1; focusWidth: 0; font: bold; margin: 7,16,7,16";

    private static final String SECONDARY_BTN_STYLE =
            "arc: 10; background: #FFFFFF; foreground: #334155; "
                    + "hoverBackground: #F1F5F9; pressedBackground: #E2E8F0; "
                    + "borderColor: #CBD5E1; disabledBackground: #F8FAFC; "
                    + "disabledText: #CBD5E1; disabledBorderColor: #E2E8F0; "
                    + "borderWidth: 1; focusWidth: 0; margin: 7,14,7,14";

    private UiFactory() {
        // Utility class
    }

    /** Kartu putih bersih (#FFFFFF) dengan sudut membulat dan border halus (#E2E8F0). */
    public static JPanel createCard(LayoutManager layout) {
        JPanel card = new JPanel(layout);
        card.setBackground(UiTheme.CARD_BG);
        card.putClientProperty(FlatClientProperties.STYLE, CARD_STYLE);
        return card;
    }

    /** styleClass FlatLaf: h00, h0, h1, h2, h3, h4, large, medium, small, mini. */
    public static JLabel createLabel(String text, String styleClass, Color foreground) {
        JLabel label = new JLabel(text);
        label.putClientProperty(FlatClientProperties.STYLE_CLASS, styleClass);
        label.setForeground(foreground);
        return label;
    }

    public static JLabel createPageTitle(String text) {
        JLabel label = new JLabel(text);
        label.setFont(UiTheme.FONT_PAGE_TITLE);
        label.setForeground(UiTheme.TEXT_DARK);
        return label;
    }

    public static JLabel createTitle(String text) {
        JLabel label = new JLabel(text);
        label.setFont(UiTheme.FONT_SECTION_TITLE);
        label.setForeground(UiTheme.TEXT_DARK);
        return label;
    }

    public static JLabel createSubtitle(String text) {
        JLabel label = new JLabel(text);
        label.setFont(UiTheme.FONT_SUBTITLE);
        label.setForeground(UiTheme.TEXT_DARK);
        return label;
    }

    public static JLabel createMuted(String text) {
        JLabel label = new JLabel(text);
        label.setFont(UiTheme.FONT_SMALL);
        label.setForeground(UiTheme.TEXT_MUTED);
        return label;
    }

    /** Mengubah tampilan JLabel menjadi badge berbentuk pill membulat. */
    public static void applyPillStyle(JLabel label, String text, Color fg, Color bg, Color border) {
        label.setText(text);
        label.setFont(UiTheme.FONT_SMALL_BOLD);
        label.setForeground(fg);
        label.setOpaque(false);
        String style = String.format(
                "arc: 999; background: %s; border: 4,12,4,12,%s,1,999",
                toHex(bg), toHex(border));
        label.putClientProperty(FlatClientProperties.STYLE, style);
        label.repaint();
    }

    public static JButton createPrimaryButton(String text) {
        return createStyledButton(text, PRIMARY_BTN_STYLE);
    }

    public static JButton createWarningButton(String text) {
        return createStyledButton(text, WARNING_BTN_STYLE);
    }

    public static JButton createSecondaryButton(String text) {
        return createStyledButton(text, SECONDARY_BTN_STYLE);
    }

    public static JButton createDangerButton(String text) {
        return createStyledButton(text, DANGER_BTN_STYLE);
    }

    public static JTextField createTextField(String placeholder) {
        JTextField field = new JTextField();
        field.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, placeholder);
        return field;
    }

    /** Menerapkan gaya tabel SaaS modern: tinggi baris 36px, tanpa garis vertikal, dan efek hover #EFF6FF. */
    public static void styleTable(JTable table) {
        table.setRowHeight(36);
        table.setShowHorizontalLines(true);
        table.setShowVerticalLines(false);
        table.setFillsViewportHeight(true);
        table.setBackground(UiTheme.CARD_BG);
        table.setGridColor(UiTheme.SURFACE_MUTED);
        table.setSelectionBackground(UiTheme.ACCENT_TINT);
        table.setSelectionForeground(UiTheme.TEXT_DARK);
        table.getTableHeader().setReorderingAllowed(false);
        table.getTableHeader().setFont(UiTheme.FONT_SMALL_BOLD);
        table.getTableHeader().setBackground(UiTheme.SURFACE_MUTED);
        table.getTableHeader().setForeground(UiTheme.TEXT_SUBTLE);
        table.setDefaultRenderer(Object.class, new ModernCellRenderer());
        table.setDefaultRenderer(Number.class, new ModernCellRenderer());
        table.setDefaultRenderer(Integer.class, new ModernCellRenderer());
        installHoverTracker(table);
    }

    /** Membungkus JTable ke dalam JScrollPane dengan border halus #E2E8F0. */
    public static JScrollPane createTableScrollPane(JTable table) {
        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setBorder(BorderFactory.createLineBorder(UiTheme.BORDER));
        scrollPane.getViewport().setBackground(UiTheme.CARD_BG);
        return scrollPane;
    }

    /** Memilih item combo berdasarkan primary key; tidak berubah bila id tidak ditemukan. */
    public static <T extends Identifiable> void selectById(JComboBox<T> combo, int id) {
        for (int i = 0; i < combo.getItemCount(); i++) {
            if (combo.getItemAt(i).getId() == id) {
                combo.setSelectedIndex(i);
                return;
            }
        }
    }

    private static JButton createStyledButton(String text, String flatStyle) {
        JButton button = new JButton(text);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setFocusPainted(false);
        button.putClientProperty(FlatClientProperties.STYLE, flatStyle);
        return button;
    }

    private static void installHoverTracker(JTable table) {
        table.putClientProperty(CLIENT_PROP_HOVER_ROW, -1);
        table.addMouseMotionListener(new MouseMotionAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                int row = table.rowAtPoint(e.getPoint());
                updateHoverRow(table, row);
            }
        });
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseExited(MouseEvent e) {
                updateHoverRow(table, -1);
            }
        });
    }

    private static void updateHoverRow(JTable table, int newRow) {
        Object current = table.getClientProperty(CLIENT_PROP_HOVER_ROW);
        int oldRow = current instanceof Integer idx ? idx : -1;
        if (oldRow != newRow) {
            table.putClientProperty(CLIENT_PROP_HOVER_ROW, newRow);
            table.repaint();
        }
    }

    private static String toHex(Color color) {
        return String.format("#%02X%02X%02X", color.getRed(), color.getGreen(), color.getBlue());
    }
}
