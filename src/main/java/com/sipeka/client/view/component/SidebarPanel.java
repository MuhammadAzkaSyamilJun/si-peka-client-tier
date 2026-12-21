package com.sipeka.client.view.component;

import com.formdev.flatlaf.FlatClientProperties;
import com.sipeka.client.util.NavIcons;
import com.sipeka.client.util.Session;
import com.sipeka.client.util.UiTheme;
import com.sipeka.client.view.AppMenu;
import net.miginfocom.swing.MigLayout;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * SRP: sidebar navigasi bergaya SaaS modern (#0F172A) dengan ikon vektor garis,
 * efek active pill membulat, dan transisi hover yang halus.
 */
public class SidebarPanel extends JPanel {
    private static final long serialVersionUID = 1L;

    public static final int SIDEBAR_WIDTH = 238;
    private static final int ICON_TEXT_GAP = 12;
    private static final Color INACTIVE_FG = new Color(0x94A3B8);
    private static final Color LOGOUT_FG = new Color(0xFCA5A5);

    private static final String LAYOUT_CONSTRAINTS = "wrap 1, fill, insets 20 14 18 14";
    private static final String COLUMN_CONSTRAINTS = "[0::, grow, fill]";
    private static final String ROW_CONSTRAINTS = "[]16[]8[]push[]10[]";

    private static final String MENU_INACTIVE_STYLE =
            "arc: 12; margin: 10,14,10,14; background: #0B0A14; foreground: #94A3B8; "
                    + "hoverBackground: #1A172B; pressedBackground: #26213E; "
                    + "borderWidth: 0; focusWidth: 0";

    private static final String MENU_ACTIVE_STYLE =
            "arc: 12; margin: 10,14,10,14; background: #7C3AED; foreground: #FFFFFF; "
                    + "hoverBackground: #6D28D9; pressedBackground: #5B21B6; "
                    + "borderColor: #8B5CF6; borderWidth: 1; focusWidth: 0; font: bold";

    private static final String LOGOUT_STYLE =
            "arc: 12; margin: 9,14,9,14; background: #0B0A14; foreground: #FCA5A5; "
                    + "hoverBackground: #450A0A; pressedBackground: #7F1D1D; "
                    + "borderColor: #26213E; borderWidth: 1; focusWidth: 0";

    private final Map<AppMenu, JButton> menuButtons = new EnumMap<>(AppMenu.class);
    private final JButton btnLogout = new JButton("Keluar dari Akun", NavIcons.logout());
    private final boolean aksesKas;
    private transient Consumer<AppMenu> menuListener = menu -> { };
    private transient Runnable logoutListener = () -> { };

    public SidebarPanel(boolean aksesKas) {
        this.aksesKas = aksesKas;
        initializeUI();
        setupEventHandlers();
    }

    private void initializeUI() {
        setLayout(new MigLayout(LAYOUT_CONSTRAINTS, COLUMN_CONSTRAINTS, ROW_CONSTRAINTS));
        setBackground(new Color(0x0B0A14));
        setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, new Color(0x26213E)));
        setPreferredSize(new Dimension(SIDEBAR_WIDTH, 0));

        add(buildBrandHeader());

        JLabel navCaption = new JLabel("MENU UTAMA");
        navCaption.setFont(UiTheme.FONT_SMALL_BOLD);
        navCaption.setForeground(UiTheme.SIDEBAR_MUTED);
        add(navCaption, "gapleft 6");

        add(buildMenuList());
        add(buildUserBadge());

        btnLogout.setHorizontalAlignment(SwingConstants.LEFT);
        btnLogout.setIconTextGap(ICON_TEXT_GAP);
        btnLogout.setForeground(LOGOUT_FG);
        btnLogout.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnLogout.setFocusPainted(false);
        btnLogout.putClientProperty(FlatClientProperties.STYLE, LOGOUT_STYLE);
        add(btnLogout);
    }

    private void setupEventHandlers() {
        menuButtons.forEach((menu, button) -> button.addActionListener(e -> menuListener.accept(menu)));
        btnLogout.addActionListener(e -> logoutListener.run());
    }

    private JPanel buildBrandHeader() {
        JPanel brand = new JPanel(new MigLayout("insets 0 4 14 4, gapx 12", "[38!][0::, grow, fill]", "[center]"));
        brand.setOpaque(false);
        brand.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(0x26213E)));

        PillLabel iconBadge = new PillLabel("SP", SwingConstants.CENTER, 0, 0);
        iconBadge.setArc(12);
        iconBadge.setFont(UiTheme.FONT_SUBTITLE);
        iconBadge.configure("SP", Color.WHITE, new Color(0x7C3AED), new Color(0x8B5CF6));

        JPanel textStack = new JPanel(new MigLayout("wrap 1, insets 0, gapy 1", "[0::, grow, fill]"));
        textStack.setOpaque(false);
        JLabel appTitle = new JLabel("SI-PEKA");
        appTitle.setFont(UiTheme.FONT_SECTION_TITLE);
        appTitle.setForeground(Color.WHITE);
        JLabel appSubtitle = new JLabel("Esports & Kas Manager");
        appSubtitle.setFont(UiTheme.FONT_SMALL);
        appSubtitle.setForeground(new Color(0xA78BFA));
        textStack.add(appTitle);
        textStack.add(appSubtitle);

        brand.add(iconBadge, "w 38!, h 38!");
        brand.add(textStack);
        return brand;
    }

    private JPanel buildMenuList() {
        JPanel menus = new JPanel(new MigLayout("wrap 1, insets 0, gapy 4", COLUMN_CONSTRAINTS));
        menus.setOpaque(false);
        for (AppMenu menu : AppMenu.values()) {
            if (!menu.isAllowed(Session.getRole(), aksesKas)) {
                continue;
            }
            JButton button = new JButton(menu.getLabel(), NavIcons.forMenu(menu));
            button.setHorizontalAlignment(SwingConstants.LEFT);
            button.setIconTextGap(ICON_TEXT_GAP);
            button.setForeground(INACTIVE_FG);
            button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            button.setFocusPainted(false);
            button.putClientProperty(FlatClientProperties.STYLE, MENU_INACTIVE_STYLE);
            menuButtons.put(menu, button);
            menus.add(button);
        }
        return menus;
    }

    private JPanel buildUserBadge() {
        JPanel badge = new JPanel(new MigLayout("wrap 1, insets 12 14 12 14, gapy 3", COLUMN_CONSTRAINTS));
        badge.setBackground(new Color(0x131120));
        badge.putClientProperty(FlatClientProperties.STYLE, "arc: 12; background: #131120; border: 1,1,1,1,#26213E,1,12");

        String nama = Session.getNama() != null ? Session.getNama() : "Pengguna";
        String role = (Session.getRole() != null ? Session.getRole() : "-")
                + (aksesKas ? " • Akses Kas" : "");

        JLabel lblNama = new JLabel(nama);
        lblNama.setFont(UiTheme.FONT_BODY_BOLD);
        lblNama.setForeground(Color.WHITE);

        JLabel lblRole = new JLabel(role);
        lblRole.setFont(UiTheme.FONT_SMALL);
        lblRole.setForeground(UiTheme.SIDEBAR_MUTED);

        badge.add(lblNama);
        badge.add(lblRole);
        if (Session.isOfflineMode()) {
            JLabel lblOffline = new JLabel("● Sesi Demo Offline");
            lblOffline.setFont(UiTheme.FONT_SMALL_BOLD);
            lblOffline.setForeground(new Color(0xFBBF24));
            badge.add(lblOffline);
        }
        return badge;
    }

    /** Menandai menu aktif dengan efek active pill biru modern & ikon putih. */
    public void setActiveMenu(AppMenu active) {
        menuButtons.forEach((menu, button) -> {
            boolean selected = menu == active;
            button.setForeground(selected ? Color.WHITE : INACTIVE_FG);
            button.putClientProperty(FlatClientProperties.STYLE,
                    selected ? MENU_ACTIVE_STYLE : MENU_INACTIVE_STYLE);
            button.repaint();
        });
    }

    public boolean isMenuVisible(AppMenu menu) {
        return menuButtons.containsKey(menu);
    }

    // ===== Setter listener =====

    public void setOnMenuSelected(Consumer<AppMenu> listener) {
        this.menuListener = Objects.requireNonNull(listener);
    }

    public void setOnLogout(Runnable listener) {
        this.logoutListener = Objects.requireNonNull(listener);
    }
}
