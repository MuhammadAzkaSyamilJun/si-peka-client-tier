package com.sipeka.client.util;

import com.formdev.flatlaf.themes.FlatMacLightLaf;

import javax.swing.UIManager;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.awt.Insets;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * SRP: pusat konfigurasi tema FlatLaf (FlatMacLightLaf), tipografi, dan palet warna SaaS modern.
 */
public final class UiTheme {

    // ===== Palet Sidebar (Slate Gelap Elegan) =====
    public static final Color SIDEBAR_BG = new Color(0x0F172A);
    public static final Color SIDEBAR_CARD = new Color(0x1E293B);
    public static final Color SIDEBAR_HOVER = new Color(0x1E293B);
    public static final Color SIDEBAR_ACTIVE_BG = new Color(0x1E3A8A);
    public static final Color SIDEBAR_TEXT = new Color(0xCBD5E1);
    public static final Color SIDEBAR_MUTED = new Color(0x94A3B8);

    // ===== Palet Kanvas, Kartu & Teks =====
    public static final Color BG_LIGHT = new Color(0xF8FAFC);
    public static final Color CARD_BG = Color.WHITE;
    public static final Color SURFACE_MUTED = new Color(0xF1F5F9);
    public static final Color BORDER = new Color(0xE2E8F0);
    public static final Color BORDER_STRONG = new Color(0xCBD5E1);
    public static final Color TEXT_DARK = new Color(0x0F172A);
    public static final Color TEXT_SUBTLE = new Color(0x334155);
    public static final Color TEXT_MUTED = new Color(0x64748B);

    // ===== Palet Aksen & Status Semantik =====
    public static final Color ACCENT = new Color(0x2563EB);
    public static final Color ACCENT_HOVER = new Color(0x1D4ED8);
    public static final Color ACCENT_SOFT = new Color(0x60A5FA);
    public static final Color ACCENT_TINT = new Color(0xEFF6FF);
    public static final Color ACCENT_BORDER = new Color(0xBFDBFE);

    public static final Color SUCCESS = new Color(0x059669);
    public static final Color SUCCESS_BG = new Color(0xECFDF5);
    public static final Color SUCCESS_BORDER = new Color(0xA7F3D0);

    public static final Color WARNING = new Color(0xD97706);
    public static final Color WARNING_HOVER = new Color(0xB45309);
    public static final Color WARNING_BG = new Color(0xFFFBEB);
    public static final Color WARNING_BORDER = new Color(0xFDE68A);

    public static final Color DANGER = new Color(0xDC2626);
    public static final Color DANGER_HOVER = new Color(0xB91C1C);
    public static final Color DANGER_BG = new Color(0xFEF2F2);
    public static final Color DANGER_BORDER = new Color(0xFECACA);

    public static final Color CYAN = new Color(0x06B6D4);

    // ===== Palet Badge Status Dark Theme =====
    public static final Color DARK_STATUS_OK_FG = new Color(0x10B981);
    public static final Color DARK_STATUS_OK_BG = new Color(0x064E3B);
    public static final Color DARK_STATUS_OK_BORDER = new Color(0x059669);
    public static final Color DARK_STATUS_BAD_FG = new Color(0xF87171);
    public static final Color DARK_STATUS_BAD_BG = new Color(0x450A0A);
    public static final Color DARK_STATUS_BAD_BORDER = new Color(0x991B1B);

    // ===== Hierarki Tipografi =====
    public static final String FONT_FAMILY = resolveFontFamily();
    public static final Font FONT_PAGE_TITLE = new Font(FONT_FAMILY, Font.BOLD, 20);
    public static final Font FONT_SECTION_TITLE = new Font(FONT_FAMILY, Font.BOLD, 16);
    public static final Font FONT_SUBTITLE = new Font(FONT_FAMILY, Font.BOLD, 14);
    public static final Font FONT_BODY = new Font(FONT_FAMILY, Font.PLAIN, 13);
    public static final Font FONT_BODY_BOLD = new Font(FONT_FAMILY, Font.BOLD, 13);
    public static final Font FONT_SMALL = new Font(FONT_FAMILY, Font.PLAIN, 12);
    public static final Font FONT_SMALL_BOLD = new Font(FONT_FAMILY, Font.BOLD, 12);
    public static final Font FONT_METRIC = new Font(FONT_FAMILY, Font.BOLD, 24);

    private UiTheme() {
        // Utility class
    }

    /** Wajib dipanggil di EDT sebelum frame pertama dibuat. */
    public static void install() {
        UIManager.put("defaultFont", FONT_BODY);
        FlatMacLightLaf.setup();

        // Sudut membulat (arc: 10-12) & fokus halus
        UIManager.put("Button.arc", 10);
        UIManager.put("Component.arc", 10);
        UIManager.put("TextComponent.arc", 10);
        UIManager.put("CheckBox.arc", 8);
        UIManager.put("ProgressBar.arc", 10);
        UIManager.put("PopupMenu.borderCornerRadius", 10);
        UIManager.put("Component.focusWidth", 1);
        UIManager.put("Component.innerFocusWidth", 0);
        UIManager.put("Component.focusColor", ACCENT);
        UIManager.put("Component.focusedBorderColor", ACCENT);
        UIManager.put("Component.borderColor", BORDER_STRONG);
        UIManager.put("Panel.background", BG_LIGHT);

        // Padding input form
        UIManager.put("TextField.margin", new Insets(6, 10, 6, 10));
        UIManager.put("PasswordField.margin", new Insets(6, 10, 6, 10));
        UIManager.put("ComboBox.padding", new Insets(6, 10, 6, 10));

        // ScrollBar ramping modern
        UIManager.put("ScrollBar.showButtons", false);
        UIManager.put("ScrollBar.width", 8);
        UIManager.put("ScrollBar.thumbArc", 999);
        UIManager.put("ScrollBar.trackArc", 999);
        UIManager.put("ScrollBar.thumbInsets", new Insets(2, 2, 2, 2));
        UIManager.put("ScrollBar.track", BG_LIGHT);
        UIManager.put("ScrollBar.thumb", BORDER_STRONG);
        UIManager.put("ScrollBar.hoverThumbColor", SIDEBAR_MUTED);

        // JTable bergaya web SaaS modern
        UIManager.put("Table.rowHeight", 36);
        UIManager.put("Table.font", FONT_BODY);
        UIManager.put("Table.foreground", TEXT_DARK);
        UIManager.put("Table.background", CARD_BG);
        UIManager.put("Table.showHorizontalLines", true);
        UIManager.put("Table.showVerticalLines", false);
        UIManager.put("Table.intercellSpacing", new Dimension(0, 1));
        UIManager.put("Table.gridColor", SURFACE_MUTED);
        UIManager.put("Table.selectionBackground", ACCENT_TINT);
        UIManager.put("Table.selectionForeground", TEXT_DARK);
        UIManager.put("Table.selectionInactiveBackground", ACCENT_TINT);
        UIManager.put("Table.selectionInactiveForeground", TEXT_DARK);
        UIManager.put("Table.cellMargins", new Insets(0, 12, 0, 12));
        UIManager.put("Table.focusCellHighlightBorder", BorderFactoryHelper.emptyCellBorder());

        UIManager.put("TableHeader.height", 38);
        UIManager.put("TableHeader.font", FONT_SMALL_BOLD);
        UIManager.put("TableHeader.background", SURFACE_MUTED);
        UIManager.put("TableHeader.foreground", TEXT_SUBTLE);
        UIManager.put("TableHeader.bottomSeparatorColor", BORDER);
        UIManager.put("TableHeader.separatorColor", SURFACE_MUTED);
        UIManager.put("TableHeader.cellMargins", new Insets(0, 12, 0, 12));

        // JTabbedPane underline bersih
        UIManager.put("TabbedPane.tabHeight", 40);
        UIManager.put("TabbedPane.tabSelectionHeight", 3);
        UIManager.put("TabbedPane.underlineColor", ACCENT);
        UIManager.put("TabbedPane.inactiveUnderlineColor", BORDER);
        UIManager.put("TabbedPane.hoverColor", SURFACE_MUTED);
        UIManager.put("TabbedPane.selectedForeground", ACCENT);
        UIManager.put("TabbedPane.foreground", TEXT_MUTED);
        UIManager.put("TabbedPane.font", FONT_BODY_BOLD);
        UIManager.put("TabbedPane.tabInsets", new Insets(8, 18, 8, 18));
    }

    private static String resolveFontFamily() {
        Set<String> available = Arrays.stream(
                        GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames())
                .collect(Collectors.toSet());
        if (available.contains("Inter")) {
            return "Inter";
        }
        if (available.contains("Segoe UI")) {
            return "Segoe UI";
        }
        return Font.SANS_SERIF;
    }

    private static final class BorderFactoryHelper {
        private BorderFactoryHelper() {
        }

        static javax.swing.border.Border emptyCellBorder() {
            return javax.swing.BorderFactory.createEmptyBorder(0, 12, 0, 12);
        }
    }
}
