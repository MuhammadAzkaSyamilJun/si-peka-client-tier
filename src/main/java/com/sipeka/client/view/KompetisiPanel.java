package com.sipeka.client.view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.ScrollPaneConstants;
import javax.swing.Scrollable;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableColumnModel;

import com.formdev.flatlaf.FlatClientProperties;
import com.sipeka.client.model.FaseKompetisi;
import com.sipeka.client.model.Pertandingan;
import com.sipeka.client.util.UiTheme;
import com.sipeka.client.view.component.PlayoffsBracketPanel;
import com.sipeka.client.view.component.ReadOnlyTableModel;
import com.sipeka.client.view.component.SimpleDocumentListener;
import com.sipeka.client.view.component.StatusCellRenderer;
import com.sipeka.client.view.component.UiFactory;

import net.miginfocom.swing.MigLayout;

/**
 * Modul 3 — View Kompetisi (MVC): hanya menyusun komponen UI (3 tab: Fase
 * Kompetisi, Pertandingan &amp; Skor, Klasemen &amp; Bracket) serta menyediakan
 * method pembaruan tampilan dan getter untuk
 * {@link com.sipeka.client.controller.KompetisiController}.
 */
public class KompetisiPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    public static final String ALL_TOURNAMENTS = "Semua Turnamen";
    public static final String STATUS_LOLOS_PLAYOFFS = "Lolos Playoffs";
    public static final String STATUS_ZONA_ELIMINASI = "Zona Eliminasi";

    private static final String[] FASE_COLS = {"ID", "Turnamen", "Nama Fase", "Tipe Fase", "Urutan", "Status"};
    private static final String[] MATCH_COLS = {"KODE", "BABAK & FASE", "JADWAL", "TIM A", "SKOR", "TIM B", "STATUS & FORMAT"};
    private static final String[] KLASEMEN_COLS = {"POS", "TEAM", "MATCH POINT", "MATCH W-L", "NET GAME WIN", "GAME W-L", "KETERANGAN"};

    private static final String[] BULAN_ID = {
        "Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agu", "Sep", "Okt", "Nov", "Des"
    };

    private static final Color KLASEMEN_HEADER_BG = new Color(0xF3F4F6);
    private static final Color KLASEMEN_HEADER_FG = new Color(0x374151);
    private static final Color KLASEMEN_BORDER = new Color(0xE5E7EB);
    private static final Color KLASEMEN_PLAYOFF_BG = new Color(0xE8F5E9);
    private static final Color KLASEMEN_PLAYOFF_FG = new Color(0x166534);
    private static final Color KLASEMEN_ELIM_FG = new Color(0xB91C1C);
    private static final Color KLASEMEN_POINT_RED = new Color(0xD32F2F);
    private static final Color MATCH_ZEBRA_BG = new Color(0xF9FAFB);
    private static final Color MATCH_HOVER_BG = new Color(0xEFF6FF);
    private static final Color BADGE_SELESAI_BG = new Color(0xDCFCE7);
    private static final Color BADGE_SELESAI_FG = new Color(0x166534);
    private static final Color BADGE_LIVE_BG = new Color(0xFEE2E2);
    private static final Color BADGE_LIVE_FG = new Color(0xB91C1C);
    private static final Color BADGE_SCHEDULE_BG = new Color(0xDBEAFE);
    private static final Color BADGE_SCHEDULE_FG = new Color(0x1D4ED8);
    private static final BadgePalette DEFAULT_BADGE_PALETTE = new BadgePalette(BADGE_SCHEDULE_BG, BADGE_SCHEDULE_FG);
    private static final Map<String, BadgePalette> STATUS_BADGE_PALETTES = Map.of(
            Pertandingan.STATUS_SELESAI, new BadgePalette(BADGE_SELESAI_BG, BADGE_SELESAI_FG),
            Pertandingan.STATUS_LIVE, new BadgePalette(BADGE_LIVE_BG, BADGE_LIVE_FG),
            Pertandingan.STATUS_TERJADWAL, DEFAULT_BADGE_PALETTE
    );

    private final JLabel lblStatus = UiFactory.createMuted("Memuat data kompetisi...");
    private final JButton btnRefresh = UiFactory.createPrimaryButton("Muat Ulang Data");
    private final JButton btnUpdateSkor = UiFactory.createSecondaryButton("Update Skor Terpilih");
    private final JComboBox<String> cbFilterStatus = new JComboBox<>(new String[]{"SEMUA", "TERJADWAL", "LIVE", "SELESAI"});

    private final JLabel lblKlasemenSubtitle = UiFactory.createMuted("Semua Turnamen • Regular Season Liga (Top 4 Lolos Playoffs)");
    private final JTextField txtCariKlasemen = UiFactory.createTextField("Cari turnamen, lokasi, atau tim (misal: Polindra, Bekasi)...");
    private final JComboBox<String> cbFilterTurnamen = new JComboBox<>(new String[]{ALL_TOURNAMENTS});
    private final JButton btnCariKlasemen = UiFactory.createPrimaryButton("Cari");
    private final JButton btnResetKlasemen = UiFactory.createSecondaryButton("Reset");

    private final ReadOnlyTableModel faseModel = new ReadOnlyTableModel(FASE_COLS);
    private final ReadOnlyTableModel matchModel = new ReadOnlyTableModel(MATCH_COLS);
    private final ReadOnlyTableModel klasemenModel = new ReadOnlyTableModel(KLASEMEN_COLS);

    private final JTable tblFase = configureTable(new JTable(faseModel));
    private final transient List<Pertandingan> displayedMatches = new ArrayList<>();
    private int hoveredMatchRow = -1;
    private final JTable tblMatch = configureMatchTable(new JTable(matchModel));
    private final JTable tblKlasemen = configureKlasemenTable(new JTable(klasemenModel));

    private final PlayoffsBracketPanel bracketPanel = new PlayoffsBracketPanel();
    private JPanel klasemenTableBox;

    public KompetisiPanel() {
        initializeUI();
    }

    private void initializeUI() {
        setLayout(new MigLayout("fill, insets 16, gapy 12", "[grow,fill]", "[][grow,fill]"));
        setOpaque(false);
        add(buildHeaderCard(), "growx, wrap");
        add(buildTabs(), "grow");
    }

    private JPanel buildHeaderCard() {
        JPanel header = UiFactory.createCard(new MigLayout("fillx, insets 14 18 14 18", "[grow][]", "[]"));
        JPanel titleBox = new JPanel(new MigLayout("wrap 1, insets 0, gapy 2"));
        titleBox.setOpaque(false);
        titleBox.add(UiFactory.createTitle("Manajemen Kompetisi Esports (Liga & Playoffs)"));
        titleBox.add(lblStatus);

        header.add(titleBox, "growx");
        header.add(btnRefresh, "aligny center");
        return header;
    }

    private JTabbedPane buildTabs() {
        JTabbedPane tabs = new JTabbedPane();
        tabs.putClientProperty(FlatClientProperties.TABBED_PANE_TAB_TYPE, FlatClientProperties.TABBED_PANE_TAB_TYPE_CARD);
        tabs.addTab("Fase Kompetisi", buildFaseTab());
        tabs.addTab("Pertandingan & Skor", buildPertandinganTab());
        tabs.addTab("Klasemen & Bracket", buildKlasemenBracketTab());
        return tabs;
    }

    private JPanel buildFaseTab() {
        JPanel card = UiFactory.createCard(new MigLayout("fill, insets 16 18 16 18, gapy 12", "[grow,fill]", "[][grow,fill]"));
        card.add(UiFactory.createLabel("Daftar Fase Kompetisi (Regular Season Liga & Babak Playoffs)", "h4", UiTheme.TEXT_DARK), "wrap");

        tblFase.getColumnModel().getColumn(0).setMaxWidth(55);
        tblFase.getColumnModel().getColumn(4).setMaxWidth(75);
        tblFase.getColumnModel().getColumn(5).setCellRenderer(new StatusCellRenderer());

        card.add(new JScrollPane(tblFase));
        return card;
    }

    private JPanel buildPertandinganTab() {
        JPanel card = UiFactory.createCard(new MigLayout("fill, insets 16 18 16 18, gapy 12", "[grow,fill]", "[][grow,fill]"));

        JPanel toolbar = new JPanel(new MigLayout("fillx, insets 0", "[grow][][][]", "[]"));
        toolbar.setOpaque(false);

        toolbar.add(UiFactory.createLabel("Jadwal & Skor Pertandingan", "h4", UiTheme.TEXT_DARK), "growx");
        toolbar.add(UiFactory.createMuted("Filter Status:"));
        toolbar.add(cbFilterStatus);
        toolbar.add(btnUpdateSkor, "hidemode 3");

        JScrollPane matchScroll = new JScrollPane(tblMatch);
        matchScroll.setBorder(BorderFactory.createLineBorder(KLASEMEN_BORDER));
        matchScroll.getViewport().setBackground(Color.WHITE);

        card.add(toolbar, "growx, wrap");
        card.add(matchScroll, "grow");
        return card;
    }

    private JPanel buildKlasemenBracketTab() {
        ScrollableContentPanel content = new ScrollableContentPanel();
        content.setLayout(new MigLayout("fillx, wrap 1, insets 12 4 12 8, gapy 16", "[grow,fill]", "[][]"));
        content.setOpaque(false);

        JPanel klasemenCard = UiFactory.createCard(new MigLayout("fillx, wrap 1, insets 18 20 18 20, gapy 12", "[grow,fill]", "[][][]"));

        JPanel titleBox = new JPanel(new MigLayout("wrap 1, insets 0, gapy 2", "[grow,fill]"));
        titleBox.setOpaque(false);
        JLabel lblKlasemenTitle = UiFactory.createLabel("KLASEMEN REGULAR SEASON", "h2", UiTheme.TEXT_DARK);
        lblKlasemenTitle.setFont(lblKlasemenTitle.getFont().deriveFont(Font.BOLD, 19f));
        titleBox.add(lblKlasemenTitle);
        titleBox.add(lblKlasemenSubtitle);

        txtCariKlasemen.putClientProperty(FlatClientProperties.TEXT_FIELD_SHOW_CLEAR_BUTTON, true);
        JPanel searchBar = new JPanel(new MigLayout("fillx, insets 0, gapx 8", "[grow,fill][220!][][]", "[]"));
        searchBar.setOpaque(false);
        searchBar.add(txtCariKlasemen, "growx");
        searchBar.add(cbFilterTurnamen, "growx");
        searchBar.add(btnCariKlasemen);
        searchBar.add(btnResetKlasemen);

        klasemenTableBox = new JPanel(new BorderLayout());
        klasemenTableBox.setBackground(Color.WHITE);
        klasemenTableBox.setBorder(BorderFactory.createLineBorder(KLASEMEN_BORDER));
        klasemenTableBox.add(tblKlasemen.getTableHeader(), BorderLayout.NORTH);
        klasemenTableBox.add(tblKlasemen, BorderLayout.CENTER);

        klasemenCard.add(titleBox, "growx");
        klasemenCard.add(searchBar, "growx");
        klasemenCard.add(klasemenTableBox, "growx");

        JPanel bracketCard = UiFactory.createCard(new MigLayout("fill, insets 10 12 12 12", "[grow,fill]", "[grow,fill]"));
        JScrollPane bracketScroll = new JScrollPane(bracketPanel,
                ScrollPaneConstants.VERTICAL_SCROLLBAR_NEVER,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        bracketScroll.setBorder(BorderFactory.createEmptyBorder());
        bracketScroll.getHorizontalScrollBar().setUnitIncrement(16);
        bracketScroll.getViewport().setBackground(Color.WHITE);
        bracketScroll.setWheelScrollingEnabled(false);
        bracketCard.add(bracketScroll, "grow");

        content.add(klasemenCard, "growx");
        content.add(bracketCard, "growx, h 470!");

        JScrollPane outerScroll = new JScrollPane(content,
                ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        outerScroll.setBorder(BorderFactory.createEmptyBorder());
        outerScroll.setOpaque(false);
        outerScroll.getViewport().setOpaque(false);
        outerScroll.getVerticalScrollBar().setUnitIncrement(20);

        bracketScroll.addMouseWheelListener(e -> {
            if (e.isShiftDown()) {
                JScrollBar hBar = bracketScroll.getHorizontalScrollBar();
                if (hBar != null && hBar.isVisible()) {
                    hBar.setValue(hBar.getValue() + e.getUnitsToScroll() * 16);
                    return;
                }
            }
            outerScroll.dispatchEvent(SwingUtilities.convertMouseEvent(bracketScroll, e, outerScroll));
        });

        JPanel container = new JPanel(new BorderLayout());
        container.setOpaque(false);
        container.add(outerScroll, BorderLayout.CENTER);
        return container;
    }

    // ===== Method pembaruan tampilan (dipanggil Controller) =====
    public void setStatus(String message, Color color) {
        lblStatus.setText(message);
        lblStatus.setForeground(color);
    }

    public void setRefreshEnabled(boolean enabled) {
        btnRefresh.setEnabled(enabled);
    }

    public void setUpdateSkorVisible(boolean visible) {
        btnUpdateSkor.setVisible(visible);
    }

    public void setKlasemenSubtitle(String subtitle) {
        lblKlasemenSubtitle.setText(subtitle);
    }

    public void setTurnamenFilterOptions(List<String> tournamentNames) {
        Object previous = cbFilterTurnamen.getSelectedItem();
        cbFilterTurnamen.removeAllItems();
        cbFilterTurnamen.addItem(ALL_TOURNAMENTS);
        if (tournamentNames != null) {
            for (String name : tournamentNames) {
                if (name != null && !name.isBlank()) {
                    cbFilterTurnamen.addItem(name);
                }
            }
        }
        if (previous != null && tournamentNames != null && tournamentNames.contains(previous.toString())) {
            cbFilterTurnamen.setSelectedItem(previous);
        } else {
            cbFilterTurnamen.setSelectedIndex(0);
        }
    }

    public void resetKlasemenFilters() {
        txtCariKlasemen.setText("");
        if (cbFilterTurnamen.getItemCount() > 0) {
            cbFilterTurnamen.setSelectedIndex(0);
        }
    }

    public void setFaseList(List<FaseKompetisi> faseList) {
        faseModel.setRowCount(0);
        if (faseList == null) {
            return;
        }
        for (FaseKompetisi f : faseList) {
            faseModel.addRow(new Object[]{
                f.getId(),
                safe(f.getNamaTurnamen()),
                safe(f.getNamaFase()),
                safe(f.getTipeFase()),
                f.getUrutan(),
                safe(f.getStatus())
            });
        }
    }

    public void setPertandinganList(List<Pertandingan> matches) {
        displayedMatches.clear();
        if (matches != null) {
            displayedMatches.addAll(matches);
        }
        hoveredMatchRow = -1;
        matchModel.setRowCount(0);
        for (Pertandingan m : displayedMatches) {
            String status = safe(m.getStatusMatch()).toUpperCase(Locale.ROOT);
            int bo = m.getBestOf() > 0 ? m.getBestOf() : 3;
            String skorText = Pertandingan.STATUS_TERJADWAL.equals(status)
                    ? "vs"
                    : m.getSkorA() + " - " + m.getSkorB();
            matchModel.addRow(new Object[]{
                safe(m.getKodeMatch()),
                formatBabakFase(m),
                formatJadwal(m.getTanggal(), m.getWaktu()),
                safe(m.getNamaTimA()),
                skorText,
                safe(m.getNamaTimB()),
                status + " • BO" + bo
            });
        }
    }

    public void setKlasemenRows(List<KlasemenRow> rows) {
        klasemenModel.setRowCount(0);
        int rowCount = 0;
        if (rows != null) {
            rowCount = rows.size();
            for (KlasemenRow row : rows) {
                int net = row.netGameWin();
                klasemenModel.addRow(new Object[]{
                    row.rank() + ".",
                    safe(row.teamName()),
                    row.matchPoint(),
                    row.menang() + "-" + row.kalah(),
                    (net > 0 ? "+" : "") + net,
                    row.gameWin() + "-" + row.gameLose(),
                    row.keterangan()
                });
            }
        }
        int bodyHeight = Math.max(1, rowCount) * tblKlasemen.getRowHeight();
        tblKlasemen.setPreferredSize(new Dimension(tblKlasemen.getPreferredSize().width, bodyHeight));
        if (klasemenTableBox != null) {
            klasemenTableBox.revalidate();
            klasemenTableBox.repaint();
        }
    }

    public void setBracketData(PlayoffsBracketPanel.BracketData data) {
        bracketPanel.setBracketData(data);
    }

    public void showBracketEmpty(String subtitle, String message) {
        bracketPanel.showEmptyMessage(subtitle, message);
    }

    public Optional<Integer> getSelectedMatchId() {
        int viewRow = tblMatch.getSelectedRow();
        if (viewRow < 0) {
            return Optional.empty();
        }
        int modelRow = tblMatch.convertRowIndexToModel(viewRow);
        if (modelRow < 0 || modelRow >= displayedMatches.size()) {
            return Optional.empty();
        }
        return Optional.of(displayedMatches.get(modelRow).getId());
    }

    public Optional<ScoreUpdateInput> promptUpdateScore(Pertandingan entry) {
        JSpinner spA = new JSpinner(new SpinnerNumberModel(entry.getSkorA(), 0, 10, 1));
        JSpinner spB = new JSpinner(new SpinnerNumberModel(entry.getSkorB(), 0, 10, 1));
        JComboBox<String> cbStatus = new JComboBox<>(new String[]{
            Pertandingan.STATUS_TERJADWAL,
            Pertandingan.STATUS_LIVE,
            Pertandingan.STATUS_SELESAI
        });
        cbStatus.setSelectedItem(entry.getStatusMatch());

        JPanel form = new JPanel(new MigLayout("wrap 2, insets 8", "[][120!]", "[]6[]6[]"));
        form.add(new JLabel("Skor " + safe(entry.getNamaTimA()) + ":"));
        form.add(spA, "growx");
        form.add(new JLabel("Skor " + safe(entry.getNamaTimB()) + ":"));
        form.add(spB, "growx");
        form.add(new JLabel("Status Match:"));
        form.add(cbStatus, "growx");

        int res = JOptionPane.showConfirmDialog(this, form, "Update Skor — " + safe(entry.getKodeMatch()),
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (res != JOptionPane.OK_OPTION) {
            return Optional.empty();
        }
        return Optional.of(new ScoreUpdateInput(
                (Integer) spA.getValue(),
                (Integer) spB.getValue(),
                (String) cbStatus.getSelectedItem()
        ));
    }

    public void showInfoDialog(String title, String message) {
        JOptionPane.showMessageDialog(this, message, title, JOptionPane.INFORMATION_MESSAGE);
    }

    public void showWarningDialog(String title, String message) {
        JOptionPane.showMessageDialog(this, message, title, JOptionPane.WARNING_MESSAGE);
    }

    public void showErrorDialog(String title, String message) {
        JOptionPane.showMessageDialog(this, message, title, JOptionPane.ERROR_MESSAGE);
    }

    // ===== Registrasi event & getter nilai filter untuk Controller =====
    public void onRefresh(Runnable action) {
        Objects.requireNonNull(action, "action");
        btnRefresh.addActionListener(e -> action.run());
    }

    public void onUpdateSkor(Runnable action) {
        Objects.requireNonNull(action, "action");
        btnUpdateSkor.addActionListener(e -> action.run());
    }

    public void onStatusFilterChanged(Runnable action) {
        Objects.requireNonNull(action, "action");
        cbFilterStatus.addActionListener(e -> action.run());
    }

    public void onPanelShown(Runnable action) {
        Objects.requireNonNull(action, "action");
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentShown(ComponentEvent e) {
                action.run();
            }
        });
    }

    public void onKlasemenKeywordChanged(Runnable action) {
        Objects.requireNonNull(action, "action");
        txtCariKlasemen.getDocument().addDocumentListener((SimpleDocumentListener) e -> action.run());
    }

    public void onKlasemenSearch(Runnable action) {
        Objects.requireNonNull(action, "action");
        txtCariKlasemen.addActionListener(e -> action.run());
        btnCariKlasemen.addActionListener(e -> action.run());
    }

    public void onKlasemenReset(Runnable action) {
        Objects.requireNonNull(action, "action");
        btnResetKlasemen.addActionListener(e -> action.run());
    }

    public void onTurnamenFilterChanged(Runnable action) {
        Objects.requireNonNull(action, "action");
        cbFilterTurnamen.addActionListener(e -> action.run());
    }

    public String getSelectedStatusFilter() {
        return (String) cbFilterStatus.getSelectedItem();
    }

    public String getKlasemenSearchKeyword() {
        return txtCariKlasemen.getText() == null ? "" : txtCariKlasemen.getText().trim();
    }

    public String getSelectedTurnamenFilter() {
        Object selected = cbFilterTurnamen.getSelectedItem();
        return selected != null ? selected.toString() : ALL_TOURNAMENTS;
    }

    // ===== Helper UI & Custom Renderer MPL ID Style =====
    private static JTable configureTable(JTable table) {
        table.setAutoCreateRowSorter(true);
        table.setFillsViewportHeight(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getTableHeader().setReorderingAllowed(false);
        return table;
    }

    private JTable configureMatchTable(JTable table) {
        table.setAutoCreateRowSorter(true);
        table.setFillsViewportHeight(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(42);
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setGridColor(KLASEMEN_BORDER);
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setBackground(Color.WHITE);

        JTableHeader header = table.getTableHeader();
        header.setReorderingAllowed(false);
        header.setPreferredSize(new Dimension(header.getPreferredSize().width, 38));
        header.setDefaultRenderer(new MatchHeaderRenderer());

        MatchCellRenderer textRenderer = new MatchCellRenderer();
        MatchStatusRenderer statusRenderer = new MatchStatusRenderer();
        TableColumnModel cols = table.getColumnModel();
        for (int i = 0; i < cols.getColumnCount(); i++) {
            cols.getColumn(i).setCellRenderer(i == 6 ? statusRenderer : textRenderer);
        }

        cols.getColumn(0).setMinWidth(95);
        cols.getColumn(0).setPreferredWidth(105);
        cols.getColumn(0).setMaxWidth(130);

        cols.getColumn(1).setMinWidth(150);
        cols.getColumn(1).setPreferredWidth(180);

        cols.getColumn(2).setMinWidth(120);
        cols.getColumn(2).setPreferredWidth(135);
        cols.getColumn(2).setMaxWidth(155);

        cols.getColumn(3).setMinWidth(165);
        cols.getColumn(3).setPreferredWidth(210);

        cols.getColumn(4).setMinWidth(68);
        cols.getColumn(4).setPreferredWidth(75);
        cols.getColumn(4).setMaxWidth(95);

        cols.getColumn(5).setMinWidth(165);
        cols.getColumn(5).setPreferredWidth(210);

        cols.getColumn(6).setMinWidth(130);
        cols.getColumn(6).setPreferredWidth(145);
        cols.getColumn(6).setMaxWidth(175);

        table.addMouseMotionListener(new MouseMotionAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                int row = table.rowAtPoint(e.getPoint());
                if (row != hoveredMatchRow) {
                    hoveredMatchRow = row;
                    table.repaint();
                }
            }
        });
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseExited(MouseEvent e) {
                if (hoveredMatchRow != -1) {
                    hoveredMatchRow = -1;
                    table.repaint();
                }
            }
        });
        return table;
    }

    private static String formatBabakFase(Pertandingan m) {
        String babak = m.getBabak();
        if (babak != null && !babak.isBlank() && !"-".equals(babak.trim())) {
            return babak.trim();
        }
        return safe(m.getNamaFase());
    }

    private static String formatJadwal(String tanggal, String waktu) {
        String tglText = "-";
        if (tanggal != null && !tanggal.isBlank() && !"-".equals(tanggal.trim())) {
            String trimmed = tanggal.trim();
            try {
                LocalDate date = LocalDate.parse(trimmed);
                tglText = String.format("%02d %s", date.getDayOfMonth(), BULAN_ID[date.getMonthValue() - 1]);
            } catch (DateTimeParseException e) {
                tglText = trimmed;
            }
        }
        String jamText = "";
        if (waktu != null && !waktu.isBlank() && !"-".equals(waktu.trim())) {
            String trimmed = waktu.trim();
            jamText = trimmed.length() >= 5 ? trimmed.substring(0, 5) : trimmed;
        }
        return jamText.isEmpty() ? tglText : tglText + " • " + jamText;
    }

    private static int matchColumnAlignment(int column) {
        return switch (column) {
            case 2, 4, 6 ->
                SwingConstants.CENTER;
            case 3 ->
                SwingConstants.RIGHT;
            default ->
                SwingConstants.LEFT;
        };
    }

    private Color matchRowBackground(JTable table, boolean isSelected, int viewRow) {
        if (isSelected) {
            return table.getSelectionBackground();
        }
        if (viewRow == hoveredMatchRow) {
            return MATCH_HOVER_BG;
        }
        return viewRow % 2 == 1 ? MATCH_ZEBRA_BG : Color.WHITE;
    }

    private static final class MatchHeaderRenderer extends DefaultTableCellRenderer {

        private static final long serialVersionUID = 1L;

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                boolean hasFocus, int row, int column) {
            super.getTableCellRendererComponent(table, value, false, false, row, column);
            setBackground(KLASEMEN_HEADER_BG);
            setForeground(KLASEMEN_HEADER_FG);
            setFont(getFont().deriveFont(Font.BOLD, 11.5f));
            setHorizontalAlignment(matchColumnAlignment(column));
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, KLASEMEN_BORDER),
                    BorderFactory.createEmptyBorder(0, 10, 0, 10)
            ));
            setOpaque(true);
            return this;
        }
    }

    private final class MatchCellRenderer extends DefaultTableCellRenderer {

        private static final long serialVersionUID = 1L;

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                boolean hasFocus, int row, int column) {
            super.getTableCellRendererComponent(table, value, isSelected, false, row, column);
            setBackground(matchRowBackground(table, isSelected, row));
            setHorizontalAlignment(matchColumnAlignment(column));
            setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));

            int modelRow = table.convertRowIndexToModel(row);
            Pertandingan match = (modelRow >= 0 && modelRow < displayedMatches.size())
                    ? displayedMatches.get(modelRow) : null;
            boolean live = match != null && match.isLive();
            boolean winA = match != null && match.isTimAMenang();
            boolean winB = match != null && match.isTimBMenang();

            Font base = table.getFont();
            if (isSelected) {
                setForeground(table.getSelectionForeground());
                boolean bold = column == 0 || column == 4 || (column == 3 && winA) || (column == 5 && winB);
                setFont(base.deriveFont(bold ? Font.BOLD : Font.PLAIN, 13f));
            } else {
                switch (column) {
                    case 0 -> {
                        setForeground(UiTheme.TEXT_DARK);
                        setFont(base.deriveFont(Font.BOLD, 12.5f));
                    }
                    case 3 -> {
                        setForeground(winA ? UiTheme.TEXT_DARK : (winB ? new Color(0x64748B) : new Color(0x1E293B)));
                        setFont(base.deriveFont(winA ? Font.BOLD : Font.PLAIN, 13f));
                    }
                    case 4 -> {
                        setForeground(live ? KLASEMEN_POINT_RED : ("vs".equals(String.valueOf(value))
                                ? new Color(0x64748B) : UiTheme.TEXT_DARK));
                        setFont(base.deriveFont(Font.BOLD, 13f));
                    }
                    case 5 -> {
                        setForeground(winB ? UiTheme.TEXT_DARK : (winA ? new Color(0x64748B) : new Color(0x1E293B)));
                        setFont(base.deriveFont(winB ? Font.BOLD : Font.PLAIN, 13f));
                    }
                    default -> {
                        setForeground(new Color(0x475569));
                        setFont(base.deriveFont(Font.PLAIN, 12.5f));
                    }
                }
            }
            setOpaque(true);
            return this;
        }
    }

    private final class MatchStatusRenderer extends DefaultTableCellRenderer {

        private static final long serialVersionUID = 1L;
        private String statusText = Pertandingan.STATUS_TERJADWAL;
        private String formatText = "BO3";
        private boolean selectedRow;

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                boolean hasFocus, int row, int column) {
            super.getTableCellRendererComponent(table, "", isSelected, false, row, column);
            selectedRow = isSelected;
            setBackground(matchRowBackground(table, isSelected, row));
            setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));

            int modelRow = table.convertRowIndexToModel(row);
            Pertandingan match = (modelRow >= 0 && modelRow < displayedMatches.size())
                    ? displayedMatches.get(modelRow) : null;
            if (match != null) {
                statusText = safe(match.getStatusMatch()).toUpperCase(Locale.ROOT);
                formatText = "BO" + (match.getBestOf() > 0 ? match.getBestOf() : 3);
            } else {
                statusText = Pertandingan.STATUS_TERJADWAL;
                formatText = "BO3";
            }
            setOpaque(true);
            return this;
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

                BadgePalette palette = STATUS_BADGE_PALETTES.getOrDefault(statusText, DEFAULT_BADGE_PALETTE);
                Color pillBg = palette.background();
                Color pillFg = palette.foreground();

                Font badgeFont = getFont().deriveFont(Font.BOLD, 10.5f);
                Font boFont = getFont().deriveFont(Font.BOLD, 10.5f);
                FontMetrics bFm = g2.getFontMetrics(badgeFont);
                FontMetrics fFm = g2.getFontMetrics(boFont);

                int pillW = bFm.stringWidth(statusText) + 14;
                int pillH = 22;
                int boW = fFm.stringWidth(formatText);
                int totalW = pillW + 6 + boW;
                int startX = Math.max(6, (getWidth() - totalW) / 2);
                int pillY = (getHeight() - pillH) / 2;

                g2.setColor(pillBg);
                g2.fillRoundRect(startX, pillY, pillW, pillH, 10, 10);

                g2.setFont(badgeFont);
                g2.setColor(pillFg);
                int textY = pillY + ((pillH - bFm.getHeight()) / 2) + bFm.getAscent();
                g2.drawString(statusText, startX + 7, textY);

                g2.setFont(boFont);
                g2.setColor(selectedRow ? getForeground() : new Color(0x64748B));
                int boY = ((getHeight() - fFm.getHeight()) / 2) + fFm.getAscent();
                g2.drawString(formatText, startX + pillW + 6, boY);
            } finally {
                g2.dispose();
            }
        }
    }

    private static JTable configureKlasemenTable(JTable table) {
        table.setAutoCreateRowSorter(false);
        table.setFillsViewportHeight(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(40);
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setGridColor(KLASEMEN_BORDER);
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setBackground(Color.WHITE);

        JTableHeader header = table.getTableHeader();
        header.setReorderingAllowed(false);
        header.setPreferredSize(new Dimension(header.getPreferredSize().width, 36));
        header.setDefaultRenderer(new KlasemenHeaderRenderer());

        KlasemenCellRenderer cellRenderer = new KlasemenCellRenderer();
        TableColumnModel cols = table.getColumnModel();
        for (int i = 0; i < cols.getColumnCount(); i++) {
            cols.getColumn(i).setCellRenderer(cellRenderer);
        }
        cols.getColumn(0).setPreferredWidth(60);
        cols.getColumn(0).setMaxWidth(75);
        cols.getColumn(1).setPreferredWidth(240);
        cols.getColumn(2).setPreferredWidth(110);
        cols.getColumn(2).setMaxWidth(135);
        cols.getColumn(3).setPreferredWidth(105);
        cols.getColumn(3).setMaxWidth(125);
        cols.getColumn(4).setPreferredWidth(115);
        cols.getColumn(4).setMaxWidth(140);
        cols.getColumn(5).setPreferredWidth(105);
        cols.getColumn(5).setMaxWidth(125);
        cols.getColumn(6).setPreferredWidth(140);
        cols.getColumn(6).setMaxWidth(175);
        return table;
    }

    private static final class KlasemenHeaderRenderer extends DefaultTableCellRenderer {

        private static final long serialVersionUID = 1L;

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                boolean hasFocus, int row, int column) {
            super.getTableCellRendererComponent(table, value, false, false, row, column);
            setBackground(KLASEMEN_HEADER_BG);
            setForeground(KLASEMEN_HEADER_FG);
            setFont(getFont().deriveFont(Font.BOLD, 11.5f));
            setHorizontalAlignment(column == 1 ? SwingConstants.LEFT : SwingConstants.CENTER);
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, KLASEMEN_BORDER),
                    BorderFactory.createEmptyBorder(0, 10, 0, 10)
            ));
            setOpaque(true);
            return this;
        }
    }

    private static final class KlasemenCellRenderer extends DefaultTableCellRenderer {

        private static final long serialVersionUID = 1L;

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                boolean hasFocus, int row, int column) {
            super.getTableCellRendererComponent(table, value, isSelected, false, row, column);
            Object statusObj = table.getModel().getValueAt(table.convertRowIndexToModel(row), 6);
            boolean lolosPlayoffs = STATUS_LOLOS_PLAYOFFS.equals(String.valueOf(statusObj));

            if (isSelected) {
                setBackground(table.getSelectionBackground());
            } else {
                setBackground(lolosPlayoffs ? KLASEMEN_PLAYOFF_BG : Color.WHITE);
            }

            Font base = table.getFont();
            setHorizontalAlignment(column == 1 ? SwingConstants.LEFT : SwingConstants.CENTER);
            setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));

            if (isSelected) {
                setForeground(table.getSelectionForeground());
                setFont(base.deriveFont(column == 1 || column == 2 || column == 4 ? Font.BOLD : Font.PLAIN));
            } else {
                switch (column) {
                    case 0, 4 -> {
                        setForeground(UiTheme.TEXT_DARK);
                        setFont(base.deriveFont(Font.BOLD, 13f));
                    }
                    case 1 -> {
                        setForeground(UiTheme.TEXT_DARK);
                        setFont(base.deriveFont(Font.BOLD, 13f));
                    }
                    case 2 -> {
                        setForeground(KLASEMEN_POINT_RED);
                        setFont(base.deriveFont(Font.BOLD, 13.5f));
                    }
                    case 6 -> {
                        setForeground(lolosPlayoffs ? KLASEMEN_PLAYOFF_FG : KLASEMEN_ELIM_FG);
                        setFont(base.deriveFont(Font.BOLD, 12f));
                    }
                    default -> {
                        setForeground(new Color(0x334155));
                        setFont(base.deriveFont(Font.PLAIN, 13f));
                    }
                }
            }
            setOpaque(true);
            return this;
        }
    }

    private static final class ScrollableContentPanel extends JPanel implements Scrollable {

        private static final long serialVersionUID = 1L;

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
            return 24;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
            return 120;
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }

    private static String safe(String text) {
        return text != null && !text.isBlank() ? text : "-";
    }

    private record BadgePalette(Color background, Color foreground) {

    }

    public record ScoreUpdateInput(int skorA, int skorB, String statusMatch) {

    }

    public record KlasemenRow(
            int rank,
            String teamName,
            int matchPoint,
            int menang,
            int kalah,
            int netGameWin,
            int gameWin,
            int gameLose,
            String keterangan) {

    }
}
