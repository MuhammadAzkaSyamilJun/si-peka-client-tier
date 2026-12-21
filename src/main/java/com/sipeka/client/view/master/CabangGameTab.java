package com.sipeka.client.view.master;

import com.formdev.flatlaf.FlatClientProperties;
import com.sipeka.client.model.CabangGame;
import com.sipeka.client.util.CurrencyFormat;
import com.sipeka.client.util.UiTheme;
import com.sipeka.client.view.UserManagementPanel;
import com.sipeka.client.view.component.AbstractCrudTab;
import com.sipeka.client.view.component.FormPanel;
import com.sipeka.client.view.component.PillLabel;
import com.sipeka.client.view.component.UiFactory;
import net.miginfocom.swing.MigLayout;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ScrollPaneConstants;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.ComponentListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * View Tab "Cabang Game" (MVC): hanya menyusun komponen UI dan menyediakan
 * method pengisian tabel/form serta getter input untuk {@link com.sipeka.client.controller.CabangGameController}.
 */
public final class CabangGameTab extends AbstractCrudTab<CabangGame> {
    private static final long serialVersionUID = 1L;

    public static final int DEFAULT_TEAM_SIZE = 5;
    public static final int MAX_TEAM_SIZE = 10;
    private static final int COMPACT_MAX_WIDTH = 640;
    private static final int MEDIUM_MAX_WIDTH = 1024;
    private static final String[] COLUMNS = {"ID", "Nama Game", "Singkatan", "Ukuran Tim Inti", "Biaya Registrasi"};

    private FormPanel formPanel;
    private int currentBreakpoint = -1;
    private final JPanel showcaseStrip = new JPanel(new MigLayout("insets 2 2 6 2, gapx 12", "", "[fill]"));
    private final List<CabangGame> showcaseGames = new ArrayList<>();
    private final JTextField txtNamaGame = UiFactory.createTextField("Contoh: Mobile Legends: Bang Bang");
    private final JTextField txtSingkatan = UiFactory.createTextField("Contoh: MLBB");
    private final JSpinner spnUkuranTim = new JSpinner(new SpinnerNumberModel(DEFAULT_TEAM_SIZE, 1, MAX_TEAM_SIZE, 1));
    private final JTextField txtBiaya = UiFactory.createTextField("Contoh: 150.000");

    public CabangGameTab() {
        super("Master Cabang Game",
                "Kelola cabang game esports yang dipertandingkan beserta kuota pemain inti dan biaya pendaftaran.",
                COLUMNS);
        initializeUI();
    }

    @Override
    protected void initializeUI() {
        super.initializeUI();
        UserManagementPanel.applyDarkCrudTab(this, statusColumns());
        installShowcaseStrip();
        installCabangBadgeRenderer();
        for (ComponentListener listener : getComponentListeners()) {
            removeComponentListener(listener);
        }
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                applyResponsiveLayout(getWidth());
            }
        });
    }

    private void installShowcaseStrip() {
        showcaseStrip.setOpaque(false);
        JScrollPane stripScroll = new JScrollPane(showcaseStrip,
                ScrollPaneConstants.VERTICAL_SCROLLBAR_NEVER,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        stripScroll.setBorder(BorderFactory.createEmptyBorder());
        stripScroll.setOpaque(false);
        stripScroll.getViewport().setOpaque(false);
        UserManagementPanel.styleDarkScrollBars(stripScroll);

        if (getComponentCount() > 0 && getComponent(0) instanceof JScrollPane outerScroll
                && outerScroll.getViewport().getView() instanceof Container wrapper
                && wrapper.getComponentCount() > 0
                && wrapper.getComponent(0) instanceof JPanel card) {
            card.add(stripScroll, "growx, h 106!, gaptop 4, gapbottom 4", 1);
        }
    }

    @Override
    public void setTableData(List<CabangGame> data) {
        super.setTableData(data);
        showcaseGames.clear();
        if (data != null) {
            showcaseGames.addAll(data);
        }
        rebuildShowcaseStrip();
    }

    @Override
    public void appendTableData(List<CabangGame> chunk) {
        super.appendTableData(chunk);
        if (chunk != null && !chunk.isEmpty()) {
            showcaseGames.addAll(chunk);
            rebuildShowcaseStrip();
        }
    }

    @Override
    public void clearTable() {
        super.clearTable();
        showcaseGames.clear();
        rebuildShowcaseStrip();
    }

    private void rebuildShowcaseStrip() {
        showcaseStrip.removeAll();
        if (showcaseGames.isEmpty()) {
            JLabel empty = new JLabel("Belum ada cabang game terdaftar.");
            empty.setFont(UiTheme.FONT_SMALL);
            empty.setForeground(new Color(0x94A3B8));
            showcaseStrip.add(empty);
        } else {
            for (int i = 0; i < showcaseGames.size(); i++) {
                showcaseStrip.add(createShowcaseCard(showcaseGames.get(i), i), "w 215!, h 92!");
            }
        }
        showcaseStrip.revalidate();
        showcaseStrip.repaint();
    }

    private JPanel createShowcaseCard(CabangGame game, int modelIndex) {
        String tag = game.getSingkatan() != null ? game.getSingkatan().trim().toUpperCase(Locale.ROOT) : "GAME";
        Color[] palette = resolveTagPalette(tag);
        Color fg = palette[0];
        Color bg = palette[1];
        Color bd = palette[2];
        String hexBorder = String.format("#%06X", bd.getRGB() & 0xFFFFFF);

        JPanel card = new JPanel(new MigLayout("fill, wrap 1, insets 10 12 10 12, gapy 5", "[grow,fill]"));
        card.setBackground(new Color(0x1A172B));
        card.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        card.putClientProperty(FlatClientProperties.STYLE,
                "arc: 12; background: #1A172B; border: 1,1,1,1," + hexBorder + ",1,12");

        JPanel topRow = new JPanel(new MigLayout("fillx, insets 0", "[pref!]push[pref!]", "[center]"));
        topRow.setOpaque(false);
        PillLabel badge = new PillLabel(tag, SwingConstants.CENTER, 2, 8);
        badge.configure(tag, fg, bg, bd);
        JLabel lblTeamSize = new JLabel(game.getUkuranTimInti() + " Pemain");
        lblTeamSize.setFont(UiTheme.FONT_SMALL);
        lblTeamSize.setForeground(new Color(0x94A3B8));
        topRow.add(badge);
        topRow.add(lblTeamSize);

        JLabel lblName = new JLabel(game.getNamaGame() != null ? game.getNamaGame() : "-");
        lblName.setFont(UiTheme.FONT_BODY_BOLD);
        lblName.setForeground(new Color(0xF8FAFC));

        JLabel lblFee = new JLabel("Biaya: " + CurrencyFormat.format(game.getBiayaRegistrasi()));
        lblFee.setFont(UiTheme.FONT_SMALL_BOLD);
        lblFee.setForeground(fg);

        card.add(topRow);
        card.add(lblName);
        card.add(lblFee);

        card.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                JTable table = getTable();
                if (modelIndex >= 0 && modelIndex < table.getModel().getRowCount()) {
                    int viewRow = table.convertRowIndexToView(modelIndex);
                    if (viewRow >= 0) {
                        table.setRowSelectionInterval(viewRow, viewRow);
                        table.scrollRectToVisible(table.getCellRect(viewRow, 0, true));
                    }
                }
            }
        });
        return card;
    }

    private static Color[] resolveTagPalette(String tag) {
        return switch (tag) {
            case "MLBB" -> new Color[]{new Color(0x38BDF8), new Color(0x082F49), new Color(0x0284C7)};
            case "VAL", "VALORANT" -> new Color[]{new Color(0xFB7185), new Color(0x4C0519), new Color(0xE11D48)};
            case "EFB", "EFOOTBALL" -> new Color[]{new Color(0x10B981), new Color(0x064E3B), new Color(0x059669)};
            case "PUBGM" -> new Color[]{new Color(0xFBBF24), new Color(0x451A03), new Color(0xD97706)};
            case "FF" -> new Color[]{new Color(0xFB923C), new Color(0x431407), new Color(0xEA580C)};
            default -> new Color[]{new Color(0xA78BFA), new Color(0x2E1065), new Color(0x7C3AED)};
        };
    }

    private void installCabangBadgeRenderer() {
        Color darkCard = new Color(0x131120);
        Color darkSurface = new Color(0x1A172B);
        Color selectionBg = new Color(0x7C3AED);
        getTable().getColumnModel().getColumn(2).setCellRenderer(new DefaultTableCellRenderer() {
            private static final long serialVersionUID = 1L;
            private String tag = "";
            private Color fg = new Color(0xA78BFA);
            private Color bg = new Color(0x2E1065);
            private Color bd = new Color(0x7C3AED);

            @Override
            public Component getTableCellRendererComponent(JTable t, Object value, boolean isSelected,
                                                           boolean hasFocus, int row, int column) {
                super.getTableCellRendererComponent(t, "", isSelected, false, row, column);
                tag = value == null ? "" : String.valueOf(value).trim().toUpperCase(Locale.ROOT);
                setFont(UiTheme.FONT_SMALL_BOLD);
                setBackground(isSelected ? selectionBg : (row % 2 == 0 ? darkCard : darkSurface));
                switch (tag) {
                    case "MLBB" -> {
                        fg = new Color(0x38BDF8);
                        bg = new Color(0x082F49);
                        bd = new Color(0x0284C7);
                    }
                    case "VAL", "VALORANT" -> {
                        fg = new Color(0xFB7185);
                        bg = new Color(0x4C0519);
                        bd = new Color(0xE11D48);
                    }
                    case "EFB", "EFOOTBALL" -> {
                        fg = new Color(0x10B981);
                        bg = new Color(0x064E3B);
                        bd = new Color(0x059669);
                    }
                    default -> {
                        fg = new Color(0xA78BFA);
                        bg = new Color(0x2E1065);
                        bd = new Color(0x7C3AED);
                    }
                }
                return this;
            }

            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (tag.isEmpty()) {
                    return;
                }
                Graphics2D g2 = (Graphics2D) g.create();
                try {
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setFont(getFont());
                    FontMetrics fm = g2.getFontMetrics();
                    int pillH = 22;
                    int textW = fm.stringWidth(tag);
                    int pillW = Math.min(textW + 20, Math.max(24, getWidth() - 16));
                    int pillY = (getHeight() - pillH) / 2;
                    g2.setColor(bg);
                    g2.fillRoundRect(12, pillY, pillW, pillH, pillH, pillH);
                    g2.setColor(bd);
                    g2.drawRoundRect(12, pillY, pillW - 1, pillH - 1, pillH, pillH);
                    g2.setColor(fg);
                    int textX = 12 + Math.max(6, (pillW - textW) / 2);
                    int textY = pillY + (pillH - fm.getHeight()) / 2 + fm.getAscent();
                    g2.drawString(tag, textX, textY);
                } finally {
                    g2.dispose();
                }
            }
        });
    }

    @Override
    protected FormPanel createFormPanel() {
        this.formPanel = new FormPanel(3);
        return this.formPanel;
    }

    private void applyResponsiveLayout(int width) {
        if (width <= 0 || formPanel == null) {
            return;
        }
        int breakpoint = width <= COMPACT_MAX_WIDTH ? 0 : (width <= MEDIUM_MAX_WIDTH ? 1 : 2);
        if (breakpoint == currentBreakpoint) {
            return;
        }
        currentBreakpoint = breakpoint;

        int cols = switch (breakpoint) {
            case 0 -> 1;
            case 1 -> 2;
            default -> 3;
        };
        formPanel.setColumns(cols);

        if (getButtonBar().getLayout() instanceof MigLayout mig) {
            if (breakpoint == 0) {
                mig.setLayoutConstraints("wrap 2, fillx, insets 2 0 4 0, gap 8, hidemode 3");
                mig.setColumnConstraints("[grow,fill][grow,fill]");
                mig.setRowConstraints("[34!][34!][34!]");
            } else {
                mig.setLayoutConstraints("fillx, insets 2 0 4 0, gapx 8, hidemode 3");
                mig.setColumnConstraints("[][][]push[][][]");
                mig.setRowConstraints("[34!]");
            }
            getButtonBar().revalidate();
            getButtonBar().repaint();
        }
        revalidate();
        repaint();
    }

    @Override
    protected void buildForm(FormPanel form) {
        form.addField("Nama Game", txtNamaGame);
        form.addField("Kode / Singkatan", txtSingkatan);
        form.addField("Ukuran Tim Inti (Pemain)", spnUkuranTim);
        form.addField("Biaya Registrasi (Rp)", txtBiaya);
    }

    @Override
    protected void configureTableColumnWidths(JTable table) {
        setColumnWidth(table, 0, 55, 65);
        setColumnWidth(table, 1, 210, 280);
        setColumnWidth(table, 2, 100, 120);
        setColumnWidth(table, 3, 120, 140);
        setColumnWidth(table, 4, 140, 170);
    }

    @Override
    protected Object[] toRow(CabangGame game) {
        return new Object[]{
                game.getId(),
                game.getNamaGame(),
                game.getSingkatan(),
                game.getUkuranTimInti(),
                CurrencyFormat.format(game.getBiayaRegistrasi())
        };
    }

    @Override
    public void fillForm(CabangGame game) {
        txtNamaGame.setText(game.getNamaGame() != null ? game.getNamaGame() : "");
        txtSingkatan.setText(game.getSingkatan() != null ? game.getSingkatan() : "");
        spnUkuranTim.setValue(Math.max(1, Math.min(MAX_TEAM_SIZE, game.getUkuranTimInti())));
        txtBiaya.setText(CurrencyFormat.formatPlain(game.getBiayaRegistrasi()));
    }

    @Override
    public void clearForm() {
        txtNamaGame.setText("");
        txtSingkatan.setText("");
        spnUkuranTim.setValue(DEFAULT_TEAM_SIZE);
        txtBiaya.setText("");
        txtNamaGame.requestFocusInWindow();
    }

    // ===== Getter input & komponen form =====

    public JTextField getTxtNamaGame() {
        return txtNamaGame;
    }

    public String getNamaGameInput() {
        return txtNamaGame.getText();
    }

    public JTextField getTxtSingkatan() {
        return txtSingkatan;
    }

    public String getSingkatanInput() {
        return txtSingkatan.getText();
    }

    public int getUkuranTimInput() {
        return (Integer) spnUkuranTim.getValue();
    }

    public JTextField getTxtBiaya() {
        return txtBiaya;
    }

    public String getBiayaInput() {
        return txtBiaya.getText();
    }
}
