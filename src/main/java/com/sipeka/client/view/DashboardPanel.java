package com.sipeka.client.view;

import com.formdev.flatlaf.FlatClientProperties;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.sipeka.client.api.ApiClient;
import com.sipeka.client.api.JsonHelper;
import com.sipeka.client.service.SampleData;
import com.sipeka.client.util.CurrencyFormat;
import com.sipeka.client.util.ErrorHandler;
import com.sipeka.client.util.Session;
import com.sipeka.client.util.UiTheme;
import com.sipeka.client.view.component.PillLabel;
import com.sipeka.client.view.component.ReadOnlyTableModel;
import com.sipeka.client.view.component.StatusCellRenderer;
import com.sipeka.client.view.component.UiFactory;
import com.sipeka.client.worker.ApiWorker;
import net.miginfocom.swing.MigLayout;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JViewport;
import javax.swing.ScrollPaneConstants;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.LayoutManager;
import java.awt.Rectangle;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.math.BigDecimal;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Dashboard ringkasan bergaya web SaaS modern:
 * dibungkus viewport Scrollable yang selalu mengikuti 100% lebar jendela (anti terpotong),
 * 4 kartu statistik (KPI) elastis sama lebar, dan tabel jadwal pertandingan terbaru.
 */
public class DashboardPanel extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final Logger LOGGER = Logger.getLogger(DashboardPanel.class.getName());

    private static final String EP_CABANG_GAME = "/cabang-game";
    private static final String EP_TIM = "/tim";
    private static final String EP_PERTANDINGAN = "/pertandingan";
    private static final String EP_KAS = "/kas";

    private static final String[] MATCH_COLUMNS = {"Kode Match", "Turnamen", "Babak", "Tim A", "Skor", "Tim B", "Status"};
    private static final int STATUS_COLUMN = 6;
    private static final int MAX_RECENT_MATCHES = 8;
    private static final String EMPTY_VALUE = "-";

    private static final Color DARK_BG = new Color(0x0B1120);
    private static final Color DARK_CARD = new Color(0x111827);
    private static final Color DARK_SURFACE = new Color(0x161F33);
    private static final Color DARK_BORDER = new Color(0x1E293B);
    private static final Color DARK_TEXT = new Color(0xF8FAFC);
    private static final Color DARK_MUTED = new Color(0x94A3B8);
    private static final Color DARK_SUBTLE = new Color(0xCBD5E1);
    private static final Color INDIGO_ACCENT = new Color(0x5B6CFA);
    private static final Color INDIGO_BG = new Color(0x1E1B4B);
    private static final Color INDIGO_BORDER = new Color(0x4338CA);
    private static final Color SKY_ACCENT = new Color(0x06B6D4);
    private static final Color SKY_BG = new Color(0x083344);
    private static final Color SKY_BORDER = new Color(0x0E7490);
    private static final Color VIOLET_ACCENT = new Color(0x8B5CF6);
    private static final Color VIOLET_BG = new Color(0x2E1065);
    private static final Color VIOLET_BORDER = new Color(0x6D28D9);
    private static final Color EMERALD_ACCENT = new Color(0x10B981);
    private static final Color EMERALD_BG = new Color(0x064E3B);
    private static final Color EMERALD_BORDER = new Color(0x059669);

    private final ReadOnlyTableModel matchTableModel = new ReadOnlyTableModel(MATCH_COLUMNS);
    private final JTable matchTable = new JTable(matchTableModel);
    private final JLabel lblMatchInfo = createDarkMuted("Klik dua kali baris pertandingan untuk melihat rincian.");
    private final JButton btnRefresh = UiFactory.createSecondaryButton("Muat Ulang");

    private final JLabel lblKpiGameVal = createMetricLabel();
    private final JLabel lblKpiGameSub = createSubMetricLabel(INDIGO_ACCENT);
    private final JLabel lblKpiTimVal = createMetricLabel();
    private final JLabel lblKpiTimSub = createSubMetricLabel(SKY_ACCENT);
    private final JLabel lblKpiMatchVal = createMetricLabel();
    private final JLabel lblKpiMatchSub = createSubMetricLabel(VIOLET_ACCENT);
    private final JLabel lblKpiExtraVal = createMetricLabel();
    private final JLabel lblKpiExtraSub = createSubMetricLabel(EMERALD_ACCENT);

    public DashboardPanel() {
        initializeUI();
        setupEventHandlers();
        loadInitialData();
    }

    private void initializeUI() {
        setLayout(new BorderLayout(0, 0));
        setOpaque(true);
        setBackground(DARK_BG);
        btnRefresh.putClientProperty(FlatClientProperties.STYLE,
                "arc: 10; background: #161F33; foreground: #E2E8F0; hoverBackground: #1E293B; "
                        + "pressedBackground: #334155; borderColor: #334155; borderWidth: 1; focusWidth: 0; font: bold; margin: 6,14,6,14");

        ViewportTrackingPanel content = new ViewportTrackingPanel(new MigLayout(
                "fill, wrap 1, insets 22 24 22 24, gapy 16",
                "[0::, grow, fill]",
                "[][][180::, grow, fill]"));
        content.setOpaque(false);
        content.add(buildWelcomeCard());
        content.add(buildKpiRow());
        content.add(buildMatchCard());

        JScrollPane scrollPane = new JScrollPane(
                content,
                ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());
        scrollPane.setOpaque(false);
        scrollPane.getViewport().setOpaque(false);
        add(scrollPane, BorderLayout.CENTER);
    }

    private void setupEventHandlers() {
        btnRefresh.addActionListener(e -> {
            if (Session.isOfflineMode()) {
                loadOfflineFallback();
            } else {
                reload();
            }
        });
        matchTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent event) {
                if (event.getClickCount() == 2 && matchTable.getSelectedRow() >= 0) {
                    showMatchDetail(matchTable.convertRowIndexToModel(matchTable.getSelectedRow()));
                }
            }
        });
    }

    private void loadInitialData() {
        if (Session.isOfflineMode()) {
            loadOfflineFallback();
        } else {
            reload();
        }
    }

    // ===== Method bisnis =====

    /** Memuat ulang semua kartu; tiap kartu berjalan di SwingWorker sendiri (saling independen). */
    public void reload() {
        loadCard(EP_CABANG_GAME, this::applyGames, lblKpiGameVal, lblKpiGameSub);
        loadCard(EP_TIM, this::applyTims, lblKpiTimVal, lblKpiTimSub);
        loadCard(EP_PERTANDINGAN, this::applyMatches, lblKpiMatchVal, lblKpiMatchSub);
        if (Session.hasAksesKas()) {
            loadCard(EP_KAS, this::applyKas, lblKpiExtraVal, lblKpiExtraSub);
        } else {
            lblKpiExtraVal.setText("Liga S1");
            lblKpiExtraSub.setText("Top 4 Lolos Playoffs");
        }
    }

    private void loadCard(String endpoint, Consumer<JsonArray> onData, JLabel lblValue, JLabel lblSubtitle) {
        ApiWorker.run(() -> JsonHelper.asArray(ApiClient.getInstance().get(endpoint)),
                onData,
                error -> markCardUnavailable(endpoint, error, lblValue, lblSubtitle));
    }

    private void markCardUnavailable(String endpoint, Exception error, JLabel lblValue, JLabel lblSubtitle) {
        lblValue.setText(EMPTY_VALUE);
        if (ErrorHandler.isEndpointMissing(error)) {
            LOGGER.log(Level.WARNING, "[Dashboard] Endpoint GET /api{0} belum tersedia (HTTP 404).", endpoint);
            lblSubtitle.setText("Endpoint /api" + endpoint + " belum tersedia");
        } else {
            LOGGER.log(Level.WARNING, "[Dashboard] Gagal memuat /api" + endpoint + ": " + ErrorHandler.describe(error), error);
            lblSubtitle.setText(ErrorHandler.isServiceUnavailable(error) ? "Server tidak terjangkau" : "Gagal memuat data");
        }
        if (EP_PERTANDINGAN.equals(endpoint)) {
            matchTableModel.setRowCount(0);
            lblMatchInfo.setText("Data pertandingan belum tersedia dari server.");
        }
    }

    private void applyGames(JsonArray games) {
        int aktif = 0;
        StringBuilder tags = new StringBuilder();
        for (JsonElement el : games) {
            JsonObject game = el.getAsJsonObject();
            if (JsonHelper.boolVal(game, "active", true)) {
                aktif++;
                if (tags.length() > 0) {
                    tags.append(" • ");
                }
                tags.append(JsonHelper.str(game, "singkatan"));
            }
        }
        lblKpiGameVal.setText(aktif + " Aktif");
        lblKpiGameSub.setText(tags.length() > 0 ? tags.toString() : "Belum ada game terdaftar");
    }

    private void applyTims(JsonArray tims) {
        int lunas = 0;
        for (JsonElement el : tims) {
            if ("LUNAS".equalsIgnoreCase(JsonHelper.str(el.getAsJsonObject(), "status_bayar"))) {
                lunas++;
            }
        }
        lblKpiTimVal.setText(tims.size() + " Tim");
        lblKpiTimSub.setText(lunas + " Lunas • " + (tims.size() - lunas) + " Belum Lunas");
    }

    private void applyMatches(JsonArray matches) {
        int live = 0;
        matchTableModel.setRowCount(0);
        for (JsonElement el : matches) {
            JsonObject match = el.getAsJsonObject();
            String status = JsonHelper.str(match, "status_match");
            if ("LIVE".equalsIgnoreCase(status)) {
                live++;
            }
            if (matchTableModel.getRowCount() < MAX_RECENT_MATCHES) {
                matchTableModel.addRow(new Object[]{
                        JsonHelper.str(match, "kode_match"),
                        JsonHelper.str(match, "nama_turnamen"),
                        JsonHelper.str(match, "babak"),
                        JsonHelper.str(match, "nama_tim_a"),
                        JsonHelper.intVal(match, "skor_a") + " - " + JsonHelper.intVal(match, "skor_b"),
                        JsonHelper.str(match, "nama_tim_b"),
                        status
                });
            }
        }
        lblKpiMatchVal.setText(matches.size() + " Match");
        lblKpiMatchSub.setText(live > 0 ? live + " Match Sedang LIVE" : "Regular Season & Playoffs");
        lblMatchInfo.setText(matches.size() == 0
                ? "Belum ada jadwal pertandingan."
                : "Klik dua kali baris pertandingan untuk melihat rincian.");
    }

    private void applyKas(JsonArray kas) {
        BigDecimal saldo = BigDecimal.ZERO;
        for (JsonElement el : kas) {
            saldo = saldo.add(JsonHelper.decimalVal(el.getAsJsonObject(), "nominal_bersih"));
        }
        lblKpiExtraVal.setText(CurrencyFormat.format(saldo));
        lblKpiExtraSub.setText("Saldo Bersih Real-time");
    }

    private void loadOfflineFallback() {
        lblKpiGameVal.setText("3 Aktif");
        lblKpiGameSub.setText("MLBB • VAL • EFB");
        lblKpiTimVal.setText("5 Tim");
        lblKpiTimSub.setText("3 Lunas • 2 Belum Lunas");
        lblKpiMatchVal.setText("12 Match");
        lblKpiMatchSub.setText("Regular Season (BO3) — Sampel");
        lblKpiExtraVal.setText(Session.hasAksesKas() ? "Rp 4.250.000" : "Liga S1");
        lblKpiExtraSub.setText(Session.hasAksesKas() ? "Khusus Panitia (Sampel)" : "Top 4 Lolos Playoffs");
        matchTableModel.setRowCount(0);
        SampleData.recentMatches().forEach(matchTableModel::addRow);
    }

    // ===== Builder UI =====

    private JPanel buildWelcomeCard() {
        JPanel card = createDarkCard(new MigLayout(
                "fillx, insets 18 22 18 22, gapx 16",
                "[0::, grow, fill][pref!]",
                "[center]"));

        JPanel textCol = new JPanel(new MigLayout("wrap 1, fillx, insets 0, gapy 4", "[0::, grow, fill]"));
        textCol.setOpaque(false);

        PillLabel seasonBadge = new PillLabel("MUSIM AKTIF • 2026", SwingConstants.LEFT, 3, 10);
        seasonBadge.configure("MUSIM AKTIF • 2026", SKY_ACCENT, SKY_BG, SKY_BORDER);

        String nama = Session.getNama() != null ? Session.getNama() : "Panitia";
        JLabel greeting = new JLabel("Selamat Datang, " + nama);
        greeting.setFont(UiTheme.FONT_PAGE_TITLE);
        greeting.setForeground(DARK_TEXT);

        JLabel desc = new JLabel("Polindra Esports League S1 (MLBB) & Polindra Valorant Cup 2026 — Format Liga & Playoffs");
        desc.setFont(UiTheme.FONT_BODY);
        desc.setForeground(DARK_MUTED);

        textCol.add(seasonBadge, "w pref!");
        textCol.add(greeting);
        textCol.add(desc);

        card.add(textCol);
        card.add(btnRefresh, "h 36!");
        return card;
    }

    private JPanel buildKpiRow() {
        JPanel kpis = new JPanel(new MigLayout(
                "insets 0, fillx, gap 16",
                "[0::, grow, fill, sg cards][0::, grow, fill, sg cards][0::, grow, fill, sg cards][0::, grow, fill, sg cards]",
                "[]"));
        kpis.setOpaque(false);

        kpis.add(createKpiCard("Cabang Game", "GM", lblKpiGameVal, lblKpiGameSub,
                INDIGO_ACCENT, INDIGO_BG, INDIGO_BORDER));
        kpis.add(createKpiCard("Tim Terdaftar", "TM", lblKpiTimVal, lblKpiTimSub,
                SKY_ACCENT, SKY_BG, SKY_BORDER));
        kpis.add(createKpiCard("Pertandingan", "VS", lblKpiMatchVal, lblKpiMatchSub,
                VIOLET_ACCENT, VIOLET_BG, VIOLET_BORDER));

        String extraTitle = Session.hasAksesKas() ? "Saldo Kas Internal" : "Fase Aktif";
        String extraTag = Session.hasAksesKas() ? "RP" : "FS";
        kpis.add(createKpiCard(extraTitle, extraTag, lblKpiExtraVal, lblKpiExtraSub,
                EMERALD_ACCENT, EMERALD_BG, EMERALD_BORDER));
        return kpis;
    }

    private JPanel createKpiCard(String title, String badgeCode, JLabel lblValue, JLabel lblSubtitle,
                                 Color accent, Color badgeBg, Color badgeBorder) {
        JPanel card = createDarkCard(new MigLayout(
                "fillx, wrap 1, insets 0, gap 0",
                "[0::, grow, fill]"));

        JPanel topBar = new JPanel();
        topBar.setBackground(accent);

        JPanel body = new JPanel(new MigLayout(
                "fillx, wrap 1, insets 16 18 18 18, gapy 8",
                "[0::, grow, fill]"));
        body.setOpaque(false);

        JPanel headRow = new JPanel(new MigLayout("fillx, insets 0, gapx 8", "[0::, grow, fill][34!]", "[center]"));
        headRow.setOpaque(false);
        JLabel lblTitle = new JLabel(title);
        lblTitle.setFont(UiTheme.FONT_SMALL_BOLD);
        lblTitle.setForeground(DARK_MUTED);

        PillLabel iconBadge = new PillLabel(badgeCode, SwingConstants.CENTER, 0, 0);
        iconBadge.setArc(10);
        iconBadge.configure(badgeCode, accent, badgeBg, badgeBorder);

        headRow.add(lblTitle);
        headRow.add(iconBadge, "w 34!, h 34!");

        body.add(headRow);
        body.add(lblValue);
        body.add(lblSubtitle);

        card.add(topBar, "growx, h 4!");
        card.add(body);
        return card;
    }

    private JPanel buildMatchCard() {
        JPanel card = createDarkCard(new MigLayout(
                "fill, wrap 1, insets 18 22 16 22, gapy 12",
                "[0::, grow, fill]",
                "[][180::, grow, fill][]"));

        JPanel titleRow = new JPanel(new MigLayout("fillx, insets 0, gapx 12", "[0::, grow, fill][pref!]", "[center]"));
        titleRow.setOpaque(false);
        JLabel lblMatchTitle = UiFactory.createTitle("Jadwal & Hasil Pertandingan Terbaru");
        lblMatchTitle.setForeground(DARK_TEXT);
        titleRow.add(lblMatchTitle);
        PillLabel tableBadge = new PillLabel("Ringkasan Match", SwingConstants.CENTER, 4, 10);
        tableBadge.configure("Ringkasan Match", DARK_SUBTLE, DARK_SURFACE, DARK_BORDER);
        titleRow.add(tableBadge);

        matchTable.setAutoCreateRowSorter(true);
        UiFactory.styleTable(matchTable);
        matchTable.setBackground(DARK_CARD);
        matchTable.setForeground(DARK_TEXT);
        matchTable.setGridColor(DARK_BORDER);
        matchTable.setSelectionBackground(DARK_BORDER);
        matchTable.setSelectionForeground(DARK_TEXT);
        matchTable.getTableHeader().setBackground(DARK_SURFACE);
        matchTable.getTableHeader().setForeground(DARK_SUBTLE);
        DefaultTableCellRenderer darkCellRenderer = new DefaultTableCellRenderer() {
            private static final long serialVersionUID = 1L;

            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                           boolean hasFocus, int row, int column) {
                super.getTableCellRendererComponent(table, value, isSelected, false, row, column);
                setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
                setForeground(DARK_TEXT);
                setBackground(isSelected ? DARK_BORDER : DARK_CARD);
                return this;
            }
        };
        matchTable.setDefaultRenderer(Object.class, darkCellRenderer);
        matchTable.setDefaultRenderer(Number.class, darkCellRenderer);
        matchTable.setDefaultRenderer(Integer.class, darkCellRenderer);
        matchTable.getColumnModel().getColumn(STATUS_COLUMN).setCellRenderer(darkCellRenderer);

        JScrollPane tableScroll = UiFactory.createTableScrollPane(matchTable);
        tableScroll.setBorder(BorderFactory.createLineBorder(DARK_BORDER));
        tableScroll.getViewport().setBackground(DARK_CARD);

        card.add(titleRow);
        card.add(tableScroll, "grow, push");
        card.add(lblMatchInfo);
        return card;
    }

    private static JPanel createDarkCard(LayoutManager layout) {
        JPanel card = new JPanel(layout);
        card.setBackground(DARK_CARD);
        card.putClientProperty(FlatClientProperties.STYLE, "arc: 14; background: #111827; border: 1,1,1,1,#1E293B,1,14");
        return card;
    }

    private static JLabel createDarkMuted(String text) {
        JLabel label = new JLabel(text);
        label.setFont(UiTheme.FONT_SMALL);
        label.setForeground(DARK_MUTED);
        return label;
    }

    private static JLabel createMetricLabel() {
        JLabel label = new JLabel(EMPTY_VALUE);
        label.setFont(UiTheme.FONT_METRIC);
        label.setForeground(DARK_TEXT);
        return label;
    }

    private static JLabel createSubMetricLabel(Color color) {
        JLabel label = new JLabel("Memuat data...");
        label.setFont(UiTheme.FONT_SMALL_BOLD);
        label.setForeground(color);
        return label;
    }

    private void showMatchDetail(int modelRow) {
        String detail = matchTableModel.getValueAt(modelRow, 3) + "  " + matchTableModel.getValueAt(modelRow, 4)
                + "  " + matchTableModel.getValueAt(modelRow, 5) + "\n" + matchTableModel.getValueAt(modelRow, 2)
                + " • " + matchTableModel.getValueAt(modelRow, STATUS_COLUMN);
        JOptionPane.showMessageDialog(this, detail, "Detail " + matchTableModel.getValueAt(modelRow, 0),
                JOptionPane.INFORMATION_MESSAGE);
    }

    /**
     * Panel Scrollable yang selalu mengunci lebar 100% mengikuti lebar viewport JScrollPane
     * (tidak pernah overflow horizontal), sambil mengizinkan scroll vertikal bila layar pendek.
     */
    private static final class ViewportTrackingPanel extends JPanel implements Scrollable {
        private static final long serialVersionUID = 1L;
        private static final int SCROLL_UNIT = 16;

        ViewportTrackingPanel(LayoutManager layout) {
            super(layout);
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
            return SCROLL_UNIT;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
            return Math.max(SCROLL_UNIT, visibleRect.height - SCROLL_UNIT * 2);
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return getParent() instanceof JViewport viewport
                    && viewport.getHeight() > super.getPreferredSize().height;
        }
    }
}
