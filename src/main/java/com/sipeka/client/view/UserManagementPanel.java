package com.sipeka.client.view;

import com.formdev.flatlaf.FlatClientProperties;
import com.sipeka.client.controller.RoleController;
import com.sipeka.client.controller.UserController;
import com.sipeka.client.util.UiTheme;
import com.sipeka.client.view.component.AbstractCrudTab;
import com.sipeka.client.view.component.CrudButtonBar;
import com.sipeka.client.view.component.FormPanel;
import com.sipeka.client.view.user.RoleTab;
import com.sipeka.client.view.user.UserTab;
import net.miginfocom.swing.MigLayout;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JSeparator;
import javax.swing.JSpinner;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.util.Locale;

/**
 * Modul 1 — Manajemen User (PIC: Nana Irawan).
 * Menyusun tab View dengan gaya underline modern FlatLaf dan menghubungkannya
 * ke masing-masing Controller MVC ({@link RoleController}, {@link UserController}).
 */
public class UserManagementPanel extends JPanel {
    private static final long serialVersionUID = 1L;

    private static final int COMPACT_MAX_WIDTH = 640;
    private static final int MEDIUM_MAX_WIDTH = 1024;

    private final JTabbedPane tabs = new JTabbedPane();
    private final RoleTab roleTab = new RoleTab();
    private final UserTab userTab = new UserTab();
    private final transient RoleController roleController;
    private final transient UserController userController;
    private int currentBreakpoint = -1;

    public UserManagementPanel() {
        initializeUI();
        this.roleController = new RoleController(roleTab);
        this.userController = new UserController(userTab);
        setupEventHandlers();
        loadInitialData();
    }

    private void initializeUI() {
        setLayout(new MigLayout("fill, insets 16 24 20 24", "[grow,fill]", "[grow,fill]"));
        setOpaque(true);
        setBackground(new Color(0x0B0A14));
        tabs.setOpaque(true);
        tabs.setBackground(new Color(0x131120));
        tabs.putClientProperty(FlatClientProperties.TABBED_PANE_TAB_TYPE,
                FlatClientProperties.TABBED_PANE_TAB_TYPE_UNDERLINED);
        tabs.putClientProperty(FlatClientProperties.STYLE,
                "tabHeight: 40; tabSelectionHeight: 3; background: #131120; foreground: #94A3B8; "
                        + "selectedBackground: #1A172B; selectedForeground: #F8FAFC; "
                        + "underlineColor: #7C3AED; inactiveUnderlineColor: #26213E; hoverColor: #1A172B");
        tabs.addTab("Role & Hak Akses", roleTab);
        tabs.addTab("Data User", userTab);
        add(tabs);
    }

    private void setupEventHandlers() {
        tabs.addChangeListener(e -> onTabChanged());
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                applyResponsiveLayout(getWidth());
            }
        });
    }

    private void applyResponsiveLayout(int width) {
        if (width <= 0) {
            return;
        }
        int breakpoint = width <= COMPACT_MAX_WIDTH ? 0 : (width <= MEDIUM_MAX_WIDTH ? 1 : 2);
        if (breakpoint == currentBreakpoint) {
            return;
        }
        currentBreakpoint = breakpoint;
        if (getLayout() instanceof MigLayout mig) {
            String insets = switch (breakpoint) {
                case 0 -> "fill, insets 8 10 12 10";
                case 1 -> "fill, insets 12 16 16 16";
                default -> "fill, insets 16 24 20 24";
            };
            mig.setLayoutConstraints(insets);
            revalidate();
            repaint();
        }
    }

    private void loadInitialData() {
        tabs.setSelectedComponent(roleTab);
    }

    private void onTabChanged() {
        if (tabs.getSelectedComponent() == userTab) {
            userController.refreshRoles();
        }
    }

    /** Memuat ulang data role dan user (mis. saat menerima event WebSocket realtime). */
    public void refreshAll() {
        roleController.reload("Sinkronisasi realtime");
        userController.reload("Sinkronisasi realtime");
        userController.refreshRoles();
    }

    // ===== Getter =====

    public RoleTab getRoleTab() {
        return roleTab;
    }

    public UserTab getUserTab() {
        return userTab;
    }

    public RoleController getRoleController() {
        return roleController;
    }

    public UserController getUserController() {
        return userController;
    }

    // ===== Helper Styling Dark PixelVault Lokal (Hanya Modul Nana) =====

    public static void applyDarkCrudTab(AbstractCrudTab<?> tab, int... statusColumns) {
        Color darkBg = new Color(0x0B0A14);
        Color darkCard = new Color(0x131120);
        Color darkSurface = new Color(0x1A172B);
        Color darkBorder = new Color(0x26213E);
        Color darkText = new Color(0xF8FAFC);
        Color darkSubtle = new Color(0xCBD5E1);
        Color darkMuted = new Color(0x94A3B8);

        tab.setOpaque(true);
        tab.setBackground(darkBg);

        if (tab.getComponentCount() > 0 && tab.getComponent(0) instanceof JScrollPane outerScroll) {
            outerScroll.setOpaque(true);
            outerScroll.setBackground(darkBg);
            outerScroll.getViewport().setOpaque(true);
            outerScroll.getViewport().setBackground(darkBg);
            styleDarkScrollBars(outerScroll);
            if (outerScroll.getViewport().getView() instanceof Container wrapper) {
                wrapper.setBackground(darkBg);
                for (Component child : wrapper.getComponents()) {
                    if (child instanceof JPanel card) {
                        card.setBackground(darkCard);
                        card.putClientProperty(FlatClientProperties.STYLE,
                                "arc: 12; background: #131120; border: 1,1,1,1,#26213E,1,12");
                        styleCardChildren(card, darkSurface, darkBorder, darkText, darkSubtle, darkMuted);
                    }
                }
            }
        }

        styleButtonBar(tab.getButtonBar());
        styleDarkTable(tab.getTable(), darkCard, darkSurface, darkBorder, darkText, darkSubtle, darkMuted, statusColumns);
    }

    private static void styleCardChildren(JPanel card, Color darkSurface, Color darkBorder,
                                          Color darkText, Color darkSubtle, Color darkMuted) {
        for (Component comp : card.getComponents()) {
            if (comp instanceof FormPanel form) {
                styleFormTree(form, darkSubtle, darkText);
            } else if (comp instanceof JSeparator sep) {
                sep.setForeground(darkBorder);
            } else if (comp instanceof JScrollPane scroll) {
                scroll.setBorder(BorderFactory.createLineBorder(darkBorder));
                scroll.getViewport().setBackground(new Color(0x131120));
                styleDarkScrollBars(scroll);
            } else if (comp instanceof JLabel lbl) {
                lbl.setForeground(darkMuted);
            } else if (comp instanceof JPanel panel && !(comp instanceof CrudButtonBar)) {
                Component[] inner = panel.getComponents();
                if (inner.length == 2 && inner[0] instanceof JLabel t && inner[1] instanceof JLabel s) {
                    t.setForeground(darkText);
                    s.setForeground(darkMuted);
                } else {
                    panel.setBackground(darkSurface);
                    panel.putClientProperty(FlatClientProperties.STYLE,
                            "arc: 12; background: #1A172B; border: 1,1,1,1,#26213E,1,12");
                    styleFormTree(panel, darkSubtle, darkText);
                }
            }
        }
    }

    private static void styleFormTree(Container container, Color labelFg, Color inputFg) {
        String inputStyle = "arc: 12; background: #1A172B; foreground: #F8FAFC; borderColor: #26213E; focusedBorderColor: #7C3AED";
        String comboStyle = "arc: 12; background: #1A172B; foreground: #F8FAFC; borderColor: #26213E; focusedBorderColor: #7C3AED; "
                + "buttonBackground: #1A172B; buttonEditableBackground: #1A172B; buttonArrowColor: #94A3B8; buttonSeparatorColor: #26213E";
        for (Component comp : container.getComponents()) {
            if (comp instanceof JLabel lbl) {
                lbl.setForeground(labelFg);
            } else if (comp instanceof JCheckBox chk) {
                chk.setForeground(inputFg);
                chk.setOpaque(false);
            } else if (comp instanceof JPasswordField || comp instanceof JTextField) {
                ((javax.swing.JComponent) comp).putClientProperty(FlatClientProperties.STYLE, inputStyle);
                comp.setForeground(inputFg);
                comp.setBackground(new Color(0x1A172B));
            } else if (comp instanceof JComboBox<?>) {
                ((javax.swing.JComponent) comp).putClientProperty(FlatClientProperties.STYLE, comboStyle);
                comp.setForeground(inputFg);
                comp.setBackground(new Color(0x1A172B));
            } else if (comp instanceof JSpinner) {
                ((javax.swing.JComponent) comp).putClientProperty(FlatClientProperties.STYLE, inputStyle);
                comp.setForeground(inputFg);
                comp.setBackground(new Color(0x1A172B));
            } else if (comp instanceof Container nested) {
                styleFormTree(nested, labelFg, inputFg);
            }
        }
    }

    private static void styleButtonBar(CrudButtonBar bar) {
        String primaryStyle = "arc: 12; background: #7C3AED; foreground: #F8FAFC; hoverBackground: #6D28D9; "
                + "pressedBackground: #5B21B6; disabledBackground: #1A172B; disabledText: #64748B; "
                + "borderWidth: 0; focusWidth: 0; font: bold; margin: 6,14,6,14";
        String warningStyle = "arc: 12; background: #F59E0B; foreground: #0B0A14; hoverBackground: #D97706; "
                + "pressedBackground: #B45309; disabledBackground: #1A172B; disabledText: #64748B; "
                + "borderWidth: 0; focusWidth: 0; font: bold; margin: 6,14,6,14";
        String dangerStyle = "arc: 12; background: #EF4444; foreground: #F8FAFC; hoverBackground: #DC2626; "
                + "pressedBackground: #B91C1C; disabledBackground: #1A172B; disabledText: #64748B; "
                + "borderWidth: 0; focusWidth: 0; font: bold; margin: 6,14,6,14";
        String utilStyle = "arc: 12; background: #1A172B; foreground: #F8FAFC; hoverBackground: #26213E; "
                + "pressedBackground: #131120; borderColor: #26213E; disabledBackground: #1A172B; "
                + "disabledText: #64748B; borderWidth: 1; focusWidth: 0; font: bold; margin: 6,14,6,14";
        String successStyle = "arc: 12; background: #10B981; foreground: #0B0A14; hoverBackground: #059669; "
                + "pressedBackground: #047857; disabledBackground: #1A172B; disabledText: #64748B; "
                + "borderWidth: 0; focusWidth: 0; font: bold; margin: 6,14,6,14";

        bar.getBtnSimpan().putClientProperty(FlatClientProperties.STYLE, primaryStyle);
        bar.getBtnUbah().putClientProperty(FlatClientProperties.STYLE, warningStyle);
        bar.getBtnHapus().putClientProperty(FlatClientProperties.STYLE, dangerStyle);
        bar.getBtnBersihkan().putClientProperty(FlatClientProperties.STYLE, utilStyle);
        bar.getBtnRefresh().putClientProperty(FlatClientProperties.STYLE, utilStyle);
        styleExtraButtons(bar, utilStyle, successStyle);
    }

    private static void styleExtraButtons(Container root, String utilStyle, String successStyle) {
        for (Component comp : root.getComponents()) {
            if (comp instanceof JButton btn) {
                String text = btn.getText();
                if ("Export CSV".equalsIgnoreCase(text)) {
                    btn.putClientProperty(FlatClientProperties.STYLE, successStyle);
                } else if (!"Simpan Data".equals(text) && !"Ubah".equals(text) && !"Hapus".equals(text)
                        && !"Bersihkan".equals(text) && !"Refresh".equals(text)) {
                    btn.putClientProperty(FlatClientProperties.STYLE, utilStyle);
                }
            } else if (comp instanceof Container nested) {
                styleExtraButtons(nested, utilStyle, successStyle);
            }
        }
    }

    private static void styleDarkTable(JTable table, Color darkCard, Color darkSurface, Color darkBorder,
                                       Color darkText, Color darkSubtle, Color darkMuted, int... statusColumns) {
        Color selectionBg = new Color(0x7C3AED);
        table.setBackground(darkCard);
        table.setForeground(darkText);
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setGridColor(darkBorder);
        table.setSelectionBackground(selectionBg);
        table.setSelectionForeground(darkText);
        table.getTableHeader().setBackground(darkSurface);
        table.getTableHeader().setForeground(darkSubtle);
        table.getTableHeader().setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, darkBorder));
        table.getTableHeader().setDefaultRenderer(new DefaultTableCellRenderer() {
            private static final long serialVersionUID = 1L;

            @Override
            public Component getTableCellRendererComponent(JTable t, Object value, boolean isSelected,
                                                           boolean hasFocus, int row, int column) {
                super.getTableCellRendererComponent(t, value, false, false, row, column);
                setBackground(darkSurface);
                setForeground(darkSubtle);
                setFont(UiTheme.FONT_SMALL_BOLD);
                setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 0, 1, 0, darkBorder),
                        BorderFactory.createEmptyBorder(0, 12, 0, 12)));
                return this;
            }
        });

        DefaultTableCellRenderer darkCell = new DefaultTableCellRenderer() {
            private static final long serialVersionUID = 1L;

            @Override
            public Component getTableCellRendererComponent(JTable t, Object value, boolean isSelected,
                                                           boolean hasFocus, int row, int column) {
                super.getTableCellRendererComponent(t, value, isSelected, false, row, column);
                setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
                setForeground(darkText);
                setBackground(isSelected ? selectionBg : (row % 2 == 0 ? darkCard : darkSurface));
                return this;
            }
        };
        table.setDefaultRenderer(Object.class, darkCell);
        table.setDefaultRenderer(Number.class, darkCell);
        table.setDefaultRenderer(Integer.class, darkCell);

        if (statusColumns != null && statusColumns.length > 0) {
            DefaultTableCellRenderer statusCell = new DefaultTableCellRenderer() {
                private static final long serialVersionUID = 1L;
                private String rawText = "";
                private Color fg = darkText;
                private Color bg = darkSurface;
                private Color bd = darkBorder;

                @Override
                public Component getTableCellRendererComponent(JTable t, Object value, boolean isSelected,
                                                               boolean hasFocus, int row, int column) {
                    super.getTableCellRendererComponent(t, "", isSelected, false, row, column);
                    rawText = value == null ? "" : String.valueOf(value).trim();
                    setFont(UiTheme.FONT_SMALL_BOLD);
                    setBackground(isSelected ? selectionBg : (row % 2 == 0 ? darkCard : darkSurface));
                    String upper = rawText.toUpperCase(Locale.ROOT);
                    if (upper.startsWith("BELUM") || upper.startsWith("NONAKTIF") || upper.startsWith("FALSE")
                            || upper.startsWith("DITOLAK")) {
                        fg = new Color(0xFCA5A5);
                        bg = new Color(0x450A0A);
                        bd = new Color(0xEF4444);
                    } else if (upper.startsWith("CADANGAN") || upper.startsWith("PENDING")) {
                        fg = new Color(0xFBBF24);
                        bg = new Color(0x451A03);
                        bd = new Color(0xB45309);
                    } else if (upper.startsWith("INTI")) {
                        fg = new Color(0x38BDF8);
                        bg = new Color(0x082F49);
                        bd = new Color(0x0284C7);
                    } else {
                        fg = new Color(0x10B981);
                        bg = new Color(0x064E3B);
                        bd = new Color(0x059669);
                    }
                    return this;
                }

                @Override
                protected void paintComponent(Graphics g) {
                    super.paintComponent(g);
                    if (rawText.isEmpty() || "-".equals(rawText)) {
                        g.setColor(darkMuted);
                        return;
                    }
                    Graphics2D g2 = (Graphics2D) g.create();
                    try {
                        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                        g2.setFont(getFont());
                        FontMetrics fm = g2.getFontMetrics();
                        int pillH = 22;
                        int textW = fm.stringWidth(rawText);
                        int pillW = Math.min(textW + 20, Math.max(24, getWidth() - 16));
                        int pillY = (getHeight() - pillH) / 2;
                        g2.setColor(bg);
                        g2.fillRoundRect(12, pillY, pillW, pillH, pillH, pillH);
                        g2.setColor(bd);
                        g2.drawRoundRect(12, pillY, pillW - 1, pillH - 1, pillH, pillH);
                        g2.setColor(fg);
                        int textX = 12 + Math.max(6, (pillW - textW) / 2);
                        int textY = pillY + (pillH - fm.getHeight()) / 2 + fm.getAscent();
                        g2.drawString(rawText, textX, textY);
                    } finally {
                        g2.dispose();
                    }
                }
            };
            for (int col : statusColumns) {
                table.getColumnModel().getColumn(col).setCellRenderer(statusCell);
            }
        }
    }

    public static void styleDarkScrollBars(JScrollPane scrollPane) {
        String barStyle = "track: #0B0A14; thumb: #26213E; width: 8";
        scrollPane.getVerticalScrollBar().putClientProperty(FlatClientProperties.STYLE, barStyle);
        scrollPane.getHorizontalScrollBar().putClientProperty(FlatClientProperties.STYLE, barStyle);
    }
}
