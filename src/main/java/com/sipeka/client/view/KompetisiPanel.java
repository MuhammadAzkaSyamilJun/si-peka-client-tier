package com.sipeka.client.view;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.LinearGradientPaint;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.awt.geom.AffineTransform;
import java.awt.geom.GeneralPath;
import java.awt.geom.RoundRectangle2D;
import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.ScrollPaneConstants;
import javax.swing.Scrollable;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableColumn;
import javax.swing.table.TableColumnModel;

import com.formdev.flatlaf.FlatClientProperties;
import com.sipeka.client.model.FaseKompetisi;
import com.sipeka.client.model.Pertandingan;
import com.sipeka.client.util.UiTheme;
import com.sipeka.client.view.component.PlayoffsBracketPanel;
import com.sipeka.client.view.component.ReadOnlyTableModel;
import com.sipeka.client.view.component.SimpleDocumentListener;

import net.miginfocom.swing.MigLayout;

/**
 * Modul 3 — View Kompetisi (MVC): mengusung tampilan "Esports Arena Slate–Violet–Gold"
 * dengan Hero Banner gradasi ungu-violet beraksen geometris bersih, strip status gelap,
 * tombol aksi kuning-emas tegas, serta kontrak callback SOLID untuk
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

    // ===== Palet "Esports Arena Dark (Slate-Violet-Gold)" =====
    private static final Color CANVAS_BG = new Color(0x111827);
    private static final Color CARD_BG = new Color(0x192338);
    private static final Color CARD_BORDER = new Color(0x263552);

    private static final Color HERO_PURPLE_START = new Color(0x3B1775);
    private static final Color HERO_VIOLET_MID = new Color(0x6D28D9);
    private static final Color HERO_MAGENTA_END = new Color(0x9333EA);
    private static final Color HERO_BORDER = new Color(167, 139, 250, 90);
    private static final Color HERO_RIBBON = new Color(255, 255, 255, 16);
    private static final Color HERO_SUBTITLE = new Color(0xE9D5FF);
    private static final Color HERO_STRIP_BG = new Color(15, 23, 42, 148);
    private static final Color HERO_STRIP_DIVIDER = new Color(255, 255, 255, 24);

    private static final Color TABLE_HEADER_BG = new Color(0x141D30);
    private static final Color TABLE_HEADER_FG = new Color(0x94A3B8);
    private static final Color TABLE_DIVIDER = new Color(0x22304B);
    private static final Color TABLE_ROW_ALT_BG = new Color(0x1E2A44);
    private static final Color TABLE_SELECTED_BG = new Color(0x2A2754);

    private static final Color INPUT_BG = new Color(0x131C2E);
    private static final Color INPUT_FG = new Color(0xF1F5F9);
    private static final Color TEXT_PRIMARY = new Color(0xF8FAFC);
    private static final Color TEXT_BODY = new Color(0xCBD5E1);
    private static final Color TEXT_MUTED = new Color(0x8596B0);

    private static final Color ACCENT_GOLD = new Color(0xFACC15);
    private static final Color ACCENT_VIOLET = new Color(0x7C3AED);
    private static final Color TAB_STRIP_BG = new Color(0x141D30);
    private static final Color TAB_ACTIVE_BG = new Color(0x263552);
    private static final Color TAB_HOVER_BG = new Color(0x1E2A44);

    private static final Color STATUS_GREEN = new Color(0x22C55E);
    private static final Color STATUS_EMERALD_TEXT = new Color(0x34D399);
    private static final Color STATUS_GOLD_TEXT = new Color(0xFACC15);
    private static final Color STATUS_LIVE_TEXT = new Color(0xFB7185);

    private static final BadgePalette PALETTE_SELESAI = new BadgePalette(
            new Color(0x10382C), new Color(0x34D399), new Color(0x1D5E4A));
    private static final BadgePalette PALETTE_SCHEDULE = new BadgePalette(
            new Color(0x27225A), new Color(0xC4B5FD), new Color(0x4C3FA8));
    private static final BadgePalette PALETTE_PENDING = new BadgePalette(
            new Color(0x3B2C12), new Color(0xFACC15), new Color(0x78561A));
    private static final BadgePalette PALETTE_LIVE = new BadgePalette(
            new Color(0x3E1520), new Color(0xFB7185), new Color(0x881337));

    private static final Map<String, BadgePalette> STATUS_BADGE_PALETTES = Map.of(
            Pertandingan.STATUS_SELESAI, PALETTE_SELESAI,
            "BERLANGSUNG", PALETTE_SCHEDULE,
            Pertandingan.STATUS_TERJADWAL, PALETTE_SCHEDULE,
            "BELUM_MULAI", PALETTE_PENDING,
            Pertandingan.STATUS_LIVE, PALETTE_LIVE
    );

    private static final Color BRACKET_PANEL_BG = new Color(0x0D1322);
    private static final Color BRACKET_PANEL_BORDER = new Color(0x253352);
    private static final Color BRACKET_ZONE_BG = new Color(0x131C31);
    private static final Color BRACKET_ZONE_BORDER = new Color(0x22314F);
    private static final Color BRACKET_UPPER_ACCENT = new Color(0xA855F7);
    private static final Color BRACKET_LOWER_ACCENT = new Color(0x38BDF8);
    private static final Color BRACKET_SUBLABEL_FG = new Color(0x64748B);
    private static final Color BRACKET_CARD_SHADOW = new Color(0, 0, 0, 97);
    private static final Color BRACKET_CARD_BG = new Color(0x1F2D4A);
    private static final Color BRACKET_CARD_BORDER = new Color(0x3B517D);
    private static final Color BRACKET_CARD_TOP_HIGHLIGHT = new Color(255, 255, 255, 20);
    private static final Color BRACKET_WINNER_ROW_BG = new Color(0x283B60);
    private static final Color BRACKET_LOSER_FG = new Color(0x8FA3C4);
    private static final Color BRACKET_PLACEHOLDER_FG = new Color(0x7C90B5);
    private static final Color BRACKET_SCORE_IDLE_BG = new Color(0x162138);
    private static final Color BRACKET_ROW_DIVIDER = new Color(0x32466E);
    private static final Color BRACKET_CONNECTOR = new Color(0x5C76A8);
    private static final Color BRACKET_MONO_BORDER = new Color(255, 255, 255, 31);
    private static final Color BRACKET_MONO_IDLE_BG = new Color(0x253554);
    private static final Color[] BRACKET_MONO_BG = {
            new Color(0x312E81), new Color(0x134E4A), new Color(0x7C2D12),
            new Color(0x4C1D95), new Color(0x1E3A8A)
    };
    private static final Color[] BRACKET_MONO_FG = {
            new Color(0xC7D2FE), new Color(0x99F6E4), new Color(0xFED7AA),
            new Color(0xDDD6FE), new Color(0xBFDBFE)
    };
    private static final Color BRACKET_STRIP_SELESAI_BG = new Color(0x15803D);
    private static final Color BRACKET_STRIP_SELESAI_FG = Color.WHITE;
    private static final Color BRACKET_STRIP_LIVE_BG = new Color(0xDC2626);
    private static final Color BRACKET_STRIP_LIVE_FG = Color.WHITE;
    private static final Color BRACKET_STRIP_IDLE_BG = new Color(0x2D4066);
    private static final Color BRACKET_STRIP_IDLE_FG = new Color(0xE2E8F0);
    private static final String BRACKET_CARD_STYLE = "arc: 12; background: #0D1322; border: 1,1,1,1,#253352,1,12";

    private static final String CARD_STYLE = "arc: 12; background: #192338; border: 1,1,1,1,#263552,1,12";
    private static final String GOLD_BTN_STYLE =
            "arc: 8; background: #FACC15; foreground: #0F172A; "
                    + "hoverBackground: #EAB308; pressedBackground: #CA8A04; "
                    + "disabledBackground: #334155; disabledText: #64748B; "
                    + "borderWidth: 0; focusWidth: 0; font: bold; margin: 7,14,7,14";
    private static final String SECONDARY_BTN_STYLE =
            "arc: 8; background: #24324D; foreground: #F1F5F9; "
                    + "hoverBackground: #2F4063; pressedBackground: #1E293B; "
                    + "borderColor: #36496E; disabledBackground: #192338; "
                    + "disabledText: #64748B; disabledBorderColor: #263552; "
                    + "borderWidth: 1; focusWidth: 0; font: bold; margin: 7,14,7,14";
    private static final String EMERALD_BTN_STYLE =
            "arc: 8; background: #12352C; foreground: #34D399; "
                    + "hoverBackground: #174539; pressedBackground: #0F2D25; "
                    + "borderColor: #1F6E58; disabledBackground: #192338; "
                    + "disabledText: #64748B; disabledBorderColor: #263552; "
                    + "borderWidth: 1; focusWidth: 0; font: bold; margin: 7,14,7,14";
    private static final String INPUT_STYLE =
            "arc: 8; background: #131C2E; foreground: #F1F5F9; placeholderForeground: #64748B; "
                    + "borderColor: #2B3B5B; focusedBorderColor: #A855F7; "
                    + "borderWidth: 1; focusWidth: 1; focusColor: #A855F7; margin: 6,10,6,10";
    private static final String COMBO_STYLE =
            "arc: 8; background: #131C2E; foreground: #F1F5F9; "
                    + "buttonBackground: #192338; buttonArrowColor: #94A3B8; "
                    + "borderColor: #2B3B5B; focusedBorderColor: #A855F7; "
                    + "borderWidth: 1; focusWidth: 1; focusColor: #A855F7; padding: 6,10,6,10";
    private static final String SCROLLBAR_STYLE =
            "background: #111827; track: #111827; thumb: #334155; "
                    + "hoverThumbColor: #475569; pressedThumbColor: #6D28D9";

    private static final String TAB_FASE = "FASE";
    private static final String TAB_PERTANDINGAN = "PERTANDINGAN";
    private static final String TAB_KLASEMEN = "KLASEMEN";

    private final StatusDotIcon statusDot = new StatusDotIcon(STATUS_GREEN);
    private final JLabel lblStatus = createHeroStatusLabel("Memuat data kompetisi...");
    private final JButton btnRefresh = createGoldButton("Muat Ulang Data", "Segarkan data terbaru dari server");
    private final JButton btnExportFasePdf = createEmeraldButton("Export PDF", "Cetak laporan fase ke PDF");
    private final JTextField txtCariPertandingan = createArenaTextField("Cari kode match / tim...");
    private final JButton btnCariPertandingan = createGoldButton("Cari", "Cari pertandingan sesuai kata kunci");
    private final JButton btnUpdateSkor = createSecondaryButton("Update Skor Terpilih", "Perbarui skor dan status pertandingan terpilih");
    private final JButton btnExportPertandinganPdf = createEmeraldButton("Export PDF", "Cetak laporan pertandingan ke PDF");
    private final JComboBox<String> cbFilterStatus = createArenaComboBox(new String[]{"SEMUA", "TERJADWAL", "LIVE", "SELESAI"});
    private final JLabel lblMatchPagination = createMutedLabel("Menampilkan 0 data | Halaman 1");
    private final JButton btnMatchPrev = createSecondaryButton("< Sebelumnya", "Halaman pertandingan sebelumnya");
    private final JButton btnMatchNext = createSecondaryButton("Berikutnya >", "Halaman pertandingan berikutnya");

    private final JLabel lblKlasemenSubtitle = createMutedLabel("Semua Turnamen • Regular Season Liga (Top 4 Lolos Playoffs)");
    private final JTextField txtCariKlasemen = createArenaTextField("Cari turnamen, lokasi, atau tim (misal: Polindra, Bekasi)...");
    private final JComboBox<String> cbFilterTurnamen = createArenaComboBox(new String[]{ALL_TOURNAMENTS});
    private final JButton btnCariKlasemen = createGoldButton("Cari", "Cari data klasemen sesuai kata kunci");
    private final JButton btnResetKlasemen = createSecondaryButton("Reset", "Bersihkan kata kunci & filter turnamen");
    private final JButton btnExportKlasemenBracketPdf = createEmeraldButton("Export PDF", "Cetak laporan klasemen & bracket ke PDF");

    private final ReadOnlyTableModel faseModel = new ReadOnlyTableModel(FASE_COLS);
    private final ReadOnlyTableModel matchModel = new ReadOnlyTableModel(MATCH_COLS);
    private final ReadOnlyTableModel klasemenModel = new ReadOnlyTableModel(KLASEMEN_COLS);

    private int hoveredFaseRow = -1;
    private int hoveredMatchRow = -1;
    private int hoveredKlasemenRow = -1;
    private boolean hasPrevMatchPage;
    private boolean hasNextMatchPage;
    private final transient List<Pertandingan> displayedMatches = new ArrayList<>();

    private final JTable tblFase = configureFaseTable(new JTable(faseModel));
    private final JTable tblMatch = configureMatchTable(new JTable(matchModel));
    private final JTable tblKlasemen = configureKlasemenTable(new JTable(klasemenModel));

    private final CardLayout tabCardsLayout = new CardLayout();
    private final JPanel tabCardsPanel = new JPanel(tabCardsLayout);
    private final List<ArenaTabButton> tabButtons = new ArrayList<>(3);
    private String activeTabKey = TAB_FASE;

    private enum MatchToolbarMode {
        WIDE,
        MEDIUM,
        NARROW
    }

    private enum KlasemenSearchMode {
        WIDE,
        MEDIUM,
        NARROW
    }

    private final ArenaTrophyEmblem heroEmblem = new ArenaTrophyEmblem();
    private final JPanel heroTitleBox = new JPanel(new MigLayout("wrap 1, insets 0, gapy 2", "[0::, grow, fill]"));
    private final JPanel heroTopRow = new JPanel();
    private final JPanel heroStrip = new JPanel() {
        private static final long serialVersionUID = 1L;

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setColor(HERO_STRIP_BG);
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.setColor(HERO_STRIP_DIVIDER);
                g2.drawLine(0, 0, getWidth(), 0);
            } finally {
                g2.dispose();
            }
            super.paintComponent(g);
        }
    };
    private final JLabel heroModuleTag = new JLabel("ARENA COMPETE • LIGA & PLAYOFFS");

    private final JPanel faseToolbar = new JPanel();
    private final JLabel faseTitleLabel = createSectionTitle("DAFTAR FASE KOMPETISI (REGULAR SEASON & PLAYOFFS)");
    private final JPanel matchToolbar = new JPanel();
    private final JLabel matchTitleLabel = createSectionTitle("JADWAL & SKOR PERTANDINGAN");
    private final JLabel matchStatusLabel = createMutedLabel("Status:");
    private final JPanel matchPaginationBar = new JPanel();
    private final JPanel klasemenTitleRow = new JPanel();
    private final JPanel klasemenTitleBox = new JPanel(new MigLayout("wrap 1, insets 0, gapy 2", "[0::,grow,fill]"));
    private final JPanel klasemenSearchBar = new JPanel();

    private boolean compactHeroMode;
    private boolean compactSubBarsMode;
    private MatchToolbarMode matchToolbarMode = MatchToolbarMode.WIDE;
    private KlasemenSearchMode klasemenSearchMode = KlasemenSearchMode.WIDE;

    private transient PlayoffsBracketPanel.BracketData currentBracketData;
    private String currentBracketEmptyMessage = "Belum ada pertandingan playoffs dari server.";
    private boolean singleEliminationMode;
    private JPanel klasemenTableBox;
    private JPanel klasemenEmptyNotice;
    private JPanel bracketCard;
    private JScrollPane bracketScroll;
    private JPanel bracketEmptyNotice;

    private final PlayoffsBracketPanel bracketPanel = new PlayoffsBracketPanel() {
        private static final long serialVersionUID = 1L;

        @Override
        public Dimension getPreferredSize() {
            if (currentBracketEmptyMessage == null
                    && currentBracketData != null
                    && currentBracketData.hasAnySlot()) {
                return new Dimension(730, singleEliminationMode ? 342 : 510);
            }
            return new Dimension(620, 175);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setColor(BRACKET_PANEL_BG);
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

                String subtitle = currentBracketData != null && currentBracketData.subtitle() != null
                        ? currentBracketData.subtitle()
                        : "Playoffs Bracket • BO5";
                drawArenaBracketBanner(g2, getFont(), subtitle);

                if (currentBracketEmptyMessage != null
                        || currentBracketData == null
                        || !currentBracketData.hasAnySlot()) {
                    String msg = currentBracketEmptyMessage != null
                            ? currentBracketEmptyMessage
                            : "Belum ada pertandingan playoffs dari server.";
                    g2.setFont(getFont().deriveFont(Font.PLAIN, 13f));
                    g2.setColor(TEXT_MUTED);
                    g2.drawString(msg, 24, 14 + 36 + 44);
                    return;
                }

                int cardW = 285;
                int infoH = 20;
                int boxH = 68;
                int colGap = 95;
                int rowGap = 24;
                int col1X = 32;
                int col2X = col1X + cardW + colGap;
                int midConnectorX = col1X + cardW + (colGap / 2);

                int zoneX = 16;
                int zoneW = Math.max(getWidth() - 32, (col2X + cardW + 16) - zoneX);

                // Lapis 2 — Zona UPPER / SINGLE KNOCKOUT BRACKET
                int upperZoneY = 62;
                int ubSf1Top = 112;
                int ubSf2Top = ubSf1Top + infoH + boxH + rowGap;
                int ubFinTop = (ubSf1Top + ubSf2Top) / 2;
                int upperZoneH = (ubSf2Top + infoH + boxH + 14) - upperZoneY;

                String upperTitle = singleEliminationMode ? "KNOCKOUT BRACKET" : "UPPER BRACKET";
                String upperCol2Title = singleEliminationMode ? "FINAL" : "UPPER FINAL";
                drawBracketZoneContainer(g2, getFont(), zoneX, upperZoneY, zoneW, upperZoneH,
                        upperTitle, BRACKET_UPPER_ACCENT,
                        "SEMIFINALS", col1X, upperCol2Title, col2X);

                drawArenaBracketCard(g2, getFont(), col1X, ubSf1Top, currentBracketData.ubSf1());
                drawArenaBracketCard(g2, getFont(), col1X, ubSf2Top, currentBracketData.ubSf2());
                drawArenaBracketCard(g2, getFont(), col2X, ubFinTop, currentBracketData.ubFin());

                int sf1MidY = ubSf1Top + infoH + (boxH / 2);
                int sf2MidY = ubSf2Top + infoH + (boxH / 2);
                int ubFinMidY = ubFinTop + infoH + (boxH / 2);
                boolean sf1Done = isSlotFinished(currentBracketData.ubSf1());
                boolean sf2Done = isSlotFinished(currentBracketData.ubSf2());
                drawArenaMergeConnector(g2, col1X + cardW, sf1MidY, sf2MidY,
                        midConnectorX, col2X, ubFinMidY, sf1Done, sf2Done);

                if (singleEliminationMode) {
                    return;
                }

                // Lapis 2 — Zona LOWER BRACKET (Double Elimination)
                int lowerZoneY = upperZoneY + upperZoneH + 14;
                int lbTop = lowerZoneY + 50;
                int lowerZoneH = (lbTop + infoH + boxH + 14) - lowerZoneY;

                drawBracketZoneContainer(g2, getFont(), zoneX, lowerZoneY, zoneW, lowerZoneH,
                        "LOWER BRACKET", BRACKET_LOWER_ACCENT,
                        "ROUND 1", col1X, "LOWER FINAL", col2X);

                drawArenaBracketCard(g2, getFont(), col1X, lbTop, currentBracketData.lbR1());
                drawArenaBracketCard(g2, getFont(), col2X, lbTop, currentBracketData.lbFin());

                int lbMidY = lbTop + infoH + (boxH / 2);
                boolean lbR1Done = isSlotFinished(currentBracketData.lbR1());
                drawArenaStraightConnector(g2, col1X + cardW, lbMidY, midConnectorX, col2X, lbMidY, lbR1Done);
            } finally {
                g2.dispose();
            }
        }
    };

    public KompetisiPanel() {
        initializeUI();
    }

    private void initializeUI() {
        setMinimumSize(new Dimension(0, 0));
        setLayout(new MigLayout("fill, insets 12 16 14 16, gapy 10", "[0::,grow,fill]", "[][][0::,grow,fill]"));
        setOpaque(true);
        setBackground(CANVAS_BG);
        add(buildHeroBannerCard(), "w 0::, growx, wrap");
        add(buildArenaTabBar(), "w 0::, alignx left, wrap");
        add(buildTabContent(), "w 0::, grow");

        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                applyResponsiveBreakpoints(getWidth());
            }
        });
    }

    private void applyResponsiveBreakpoints(int panelWidth) {
        if (panelWidth <= 0) {
            return;
        }
        boolean nextCompactHero = panelWidth < 780;
        if (nextCompactHero != compactHeroMode) {
            compactHeroMode = nextCompactHero;
            rebuildHeroLayout();
        }

        boolean nextCompactSubBars = panelWidth < 640;
        if (nextCompactSubBars != compactSubBarsMode) {
            compactSubBarsMode = nextCompactSubBars;
            rebuildSimpleBarsLayout();
        }

        MatchToolbarMode nextMatchMode = panelWidth >= 960
                ? MatchToolbarMode.WIDE
                : (panelWidth >= 660 ? MatchToolbarMode.MEDIUM : MatchToolbarMode.NARROW);
        if (nextMatchMode != matchToolbarMode) {
            matchToolbarMode = nextMatchMode;
            rebuildMatchToolbarLayout();
        }

        KlasemenSearchMode nextKlasemenMode = panelWidth >= 840
                ? KlasemenSearchMode.WIDE
                : (panelWidth >= 560 ? KlasemenSearchMode.MEDIUM : KlasemenSearchMode.NARROW);
        if (nextKlasemenMode != klasemenSearchMode) {
            klasemenSearchMode = nextKlasemenMode;
            rebuildKlasemenSearchLayout();
        }
    }

    private JPanel buildHeroBannerCard() {
        ArenaHeroCard hero = new ArenaHeroCard(new MigLayout("fillx, wrap 1, insets 0, gapy 0", "[0::,grow,fill]", "[][]"));

        heroTitleBox.setOpaque(false);
        JLabel title = new JLabel("MANAJEMEN KOMPETISI ESPORTS");
        title.setFont(UiTheme.FONT_SECTION_TITLE.deriveFont(Font.BOLD, 17f));
        title.setForeground(Color.WHITE);

        JLabel subtitle = new JLabel("Liga Regular Season, Jadwal Pertandingan, Klasemen & Playoffs Bracket");
        subtitle.setFont(UiTheme.FONT_SMALL.deriveFont(Font.PLAIN, 12f));
        subtitle.setForeground(HERO_SUBTITLE);

        heroTitleBox.add(title, "w 0::, growx");
        heroTitleBox.add(subtitle, "w 0::, growx");

        heroTopRow.setOpaque(false);
        heroStrip.setOpaque(false);
        heroModuleTag.setFont(UiTheme.FONT_SMALL.deriveFont(Font.BOLD, 10.5f));
        heroModuleTag.setForeground(ACCENT_GOLD);

        compactHeroMode = false;
        rebuildHeroLayout();

        hero.add(heroTopRow, "w 0::, growx");
        hero.add(heroStrip, "w 0::, growx");
        return hero;
    }

    private void rebuildHeroLayout() {
        heroTopRow.removeAll();
        heroStrip.removeAll();
        if (compactHeroMode) {
            heroTopRow.setLayout(new MigLayout("fillx, insets 12 14 10 14, gapx 10, gapy 8", "[][0::,grow,fill]", "[][]"));
            heroTopRow.add(heroEmblem, "aligny center, shrink 0");
            heroTopRow.add(heroTitleBox, "w 0::, growx, wrap");
            heroTopRow.add(btnRefresh, "span 2, alignx left");

            heroStrip.setLayout(new MigLayout("fillx, insets 6 14 6 14, gapx 8, gapy 3", "[][0::,grow,fill]", "[][]"));
            heroStrip.add(statusDot, "aligny center, shrink 0");
            heroStrip.add(lblStatus, "w 0::, growx, wrap");
            heroStrip.add(heroModuleTag, "span 2, w 0::");
        } else {
            heroTopRow.setLayout(new MigLayout("fillx, insets 12 18 10 18, gapx 12", "[][0::,grow,fill][pref!]", "[]"));
            heroTopRow.add(heroEmblem, "aligny center, shrink 0");
            heroTopRow.add(heroTitleBox, "w 0::, growx");
            heroTopRow.add(btnRefresh, "aligny center, shrink 0");

            heroStrip.setLayout(new MigLayout("fillx, insets 7 18 7 18, gapx 8", "[][0::,grow,fill][pref!]", "[]"));
            heroStrip.add(statusDot, "aligny center, shrink 0");
            heroStrip.add(lblStatus, "w 0::, growx");
            heroStrip.add(heroModuleTag, "shrink 0");
        }
        heroTopRow.revalidate();
        heroTopRow.repaint();
        heroStrip.revalidate();
        heroStrip.repaint();
    }

    private JPanel buildArenaTabBar() {
        JPanel track = new JPanel(new MigLayout("insets 4, gapx 4, gapy 4", "[pref!][pref!][pref!]", "[]")) {
            private static final long serialVersionUID = 1L;

            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                try {
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    RoundRectangle2D shape = new RoundRectangle2D.Double(0.5, 0.5, getWidth() - 1.0, getHeight() - 1.0, 10, 10);
                    g2.setColor(TAB_STRIP_BG);
                    g2.fill(shape);
                    g2.setColor(CARD_BORDER);
                    g2.draw(shape);
                } finally {
                    g2.dispose();
                }
                super.paintComponent(g);
            }
        };
        track.setOpaque(false);

        ArenaTabButton btnFase = new ArenaTabButton(TAB_FASE, "Fase Kompetisi");
        ArenaTabButton btnMatch = new ArenaTabButton(TAB_PERTANDINGAN, "Pertandingan & Skor");
        ArenaTabButton btnKlasemen = new ArenaTabButton(TAB_KLASEMEN, "Klasemen & Bracket");

        tabButtons.add(btnFase);
        tabButtons.add(btnMatch);
        tabButtons.add(btnKlasemen);

        track.add(btnFase);
        track.add(btnMatch);
        track.add(btnKlasemen);
        return track;
    }

    private JPanel buildTabContent() {
        tabCardsPanel.setOpaque(false);
        tabCardsPanel.setMinimumSize(new Dimension(0, 0));
        tabCardsPanel.add(buildFaseTab(), TAB_FASE);
        tabCardsPanel.add(buildPertandinganTab(), TAB_PERTANDINGAN);
        tabCardsPanel.add(buildKlasemenBracketTab(), TAB_KLASEMEN);
        selectTab(TAB_FASE);
        return tabCardsPanel;
    }

    private void selectTab(String key) {
        this.activeTabKey = key;
        tabCardsLayout.show(tabCardsPanel, key);
        for (ArenaTabButton btn : tabButtons) {
            btn.repaint();
        }
    }

    private JPanel buildFaseTab() {
        JPanel card = createArenaCard(new MigLayout("fill, insets 14 18 16 18, gapy 10", "[0::,grow,fill]", "[][0::,grow,fill]"));
        faseToolbar.setOpaque(false);

        JScrollPane faseScroll = createArenaScrollPane(tblFase);
        card.add(faseToolbar, "w 0::, growx, wrap");
        card.add(faseScroll, "w 0::, grow");
        return card;
    }

    private JPanel buildPertandinganTab() {
        JPanel card = createArenaCard(new MigLayout("fill, insets 14 18 14 18, gapy 10", "[0::,grow,fill]", "[][0::,grow,fill][]"));

        txtCariPertandingan.putClientProperty(FlatClientProperties.TEXT_FIELD_SHOW_CLEAR_BUTTON, true);
        cbFilterStatus.setPrototypeDisplayValue("TERJADWAL  ");
        matchToolbar.setOpaque(false);
        matchToolbarMode = MatchToolbarMode.WIDE;
        rebuildMatchToolbarLayout();

        JScrollPane matchScroll = createArenaScrollPane(tblMatch);

        btnMatchPrev.setEnabled(false);
        btnMatchNext.setEnabled(false);
        matchPaginationBar.setOpaque(false);
        compactSubBarsMode = false;
        rebuildSimpleBarsLayout();

        card.add(matchToolbar, "w 0::, growx, wrap");
        card.add(matchScroll, "w 0::, grow, wrap");
        card.add(matchPaginationBar, "w 0::, growx");
        return card;
    }

    private void rebuildMatchToolbarLayout() {
        matchToolbar.removeAll();
        if (matchToolbarMode == MatchToolbarMode.WIDE) {
            matchToolbar.setLayout(new MigLayout(
                    "fillx, insets 0, gapx 8, hidemode 3",
                    "[0::,grow,fill][160:200:240][pref!][pref!][125:140:155][pref!][pref!]",
                    "[]"));
            matchToolbar.add(matchTitleLabel, "w 0::, growx");
            matchToolbar.add(txtCariPertandingan, "w 120::, growx");
            matchToolbar.add(btnCariPertandingan, "shrink 0");
            matchToolbar.add(matchStatusLabel);
            matchToolbar.add(cbFilterStatus, "w 115:135:155, shrink 0");
            matchToolbar.add(btnUpdateSkor, "hidemode 3, shrink 0");
            matchToolbar.add(btnExportPertandinganPdf, "shrink 0");
        } else if (matchToolbarMode == MatchToolbarMode.MEDIUM) {
            matchToolbar.setLayout(new MigLayout(
                    "fillx, insets 0, gapx 8, gapy 8, hidemode 3",
                    "[0::,grow,fill][pref!][pref!][125:140:155]",
                    "[][]"));
            matchToolbar.add(matchTitleLabel, "w 0::, growx");
            matchToolbar.add(btnUpdateSkor, "hidemode 3, shrink 0");
            matchToolbar.add(btnExportPertandinganPdf, "span 2, alignx right, wrap");

            matchToolbar.add(txtCariPertandingan, "w 120::, growx");
            matchToolbar.add(btnCariPertandingan, "shrink 0");
            matchToolbar.add(matchStatusLabel);
            matchToolbar.add(cbFilterStatus, "w 115:135:155, shrink 0");
        } else {
            matchToolbar.setLayout(new MigLayout(
                    "fillx, insets 0, gapx 8, gapy 6, hidemode 3",
                    "[0::,grow,fill][pref!]",
                    "[][][]"));
            matchToolbar.add(matchTitleLabel, "span 2, w 0::, growx, wrap");
            matchToolbar.add(txtCariPertandingan, "w 80::, growx");
            matchToolbar.add(btnCariPertandingan, "shrink 0, wrap");

            JPanel actionsRow = new JPanel(new MigLayout(
                    "fillx, insets 0, gapx 6, gapy 6, hidemode 3",
                    "[pref!][0::,grow,fill][pref!][pref!]", "[]"));
            actionsRow.setOpaque(false);
            actionsRow.add(matchStatusLabel);
            actionsRow.add(cbFilterStatus, "w 105::, growx");
            actionsRow.add(btnUpdateSkor, "hidemode 3, shrink 0");
            actionsRow.add(btnExportPertandinganPdf, "shrink 0");
            matchToolbar.add(actionsRow, "span 2, w 0::, growx");
        }
        matchToolbar.revalidate();
        matchToolbar.repaint();
    }

    private void rebuildSimpleBarsLayout() {
        faseToolbar.removeAll();
        matchPaginationBar.removeAll();
        klasemenTitleRow.removeAll();

        if (compactSubBarsMode) {
            faseToolbar.setLayout(new MigLayout("fillx, insets 0, gapy 6", "[0::,grow,fill]", "[][]"));
            faseToolbar.add(faseTitleLabel, "w 0::, growx, wrap");
            faseToolbar.add(btnExportFasePdf, "alignx left");

            matchPaginationBar.setLayout(new MigLayout("fillx, insets 2 0 0 0, gapx 8, gapy 6", "[0::,grow,fill][pref!][pref!]", "[][]"));
            matchPaginationBar.add(lblMatchPagination, "span 3, w 0::, growx, wrap");
            matchPaginationBar.add(new JLabel());
            matchPaginationBar.add(btnMatchPrev, "shrink 0");
            matchPaginationBar.add(btnMatchNext, "shrink 0");

            klasemenTitleRow.setLayout(new MigLayout("fillx, insets 0, gapy 8", "[0::,grow,fill]", "[][]"));
            klasemenTitleRow.add(klasemenTitleBox, "w 0::, growx, wrap");
            klasemenTitleRow.add(btnExportKlasemenBracketPdf, "alignx left");
        } else {
            faseToolbar.setLayout(new MigLayout("fillx, insets 0, gapx 8", "[0::,grow,fill][pref!]", "[]"));
            faseToolbar.add(faseTitleLabel, "w 0::, growx");
            faseToolbar.add(btnExportFasePdf, "shrink 0");

            matchPaginationBar.setLayout(new MigLayout("fillx, insets 2 0 0 0, gapx 8", "[0::,grow,fill][pref!][pref!]", "[]"));
            matchPaginationBar.add(lblMatchPagination, "w 0::, growx");
            matchPaginationBar.add(btnMatchPrev, "shrink 0");
            matchPaginationBar.add(btnMatchNext, "shrink 0");

            klasemenTitleRow.setLayout(new MigLayout("fillx, insets 0, gapx 12", "[0::,grow,fill][pref!]", "[]"));
            klasemenTitleRow.add(klasemenTitleBox, "w 0::, growx");
            klasemenTitleRow.add(btnExportKlasemenBracketPdf, "aligny center, shrink 0");
        }

        faseToolbar.revalidate();
        faseToolbar.repaint();
        matchPaginationBar.revalidate();
        matchPaginationBar.repaint();
        klasemenTitleRow.revalidate();
        klasemenTitleRow.repaint();
    }

    private void rebuildKlasemenSearchLayout() {
        klasemenSearchBar.removeAll();
        if (klasemenSearchMode == KlasemenSearchMode.WIDE) {
            klasemenSearchBar.setLayout(new MigLayout(
                    "fillx, insets 0, gapx 8", "[0::,grow,fill][200:225:260][pref!][pref!]", "[]"));
            klasemenSearchBar.add(txtCariKlasemen, "w 120::, growx");
            klasemenSearchBar.add(cbFilterTurnamen, "w 180:225:260, growx");
            klasemenSearchBar.add(btnCariKlasemen, "shrink 0");
            klasemenSearchBar.add(btnResetKlasemen, "shrink 0");
        } else if (klasemenSearchMode == KlasemenSearchMode.MEDIUM) {
            klasemenSearchBar.setLayout(new MigLayout(
                    "fillx, insets 0, gapx 8, gapy 8", "[0::,grow,fill][pref!][pref!]", "[][]"));
            klasemenSearchBar.add(txtCariKlasemen, "span 3, w 120::, growx, wrap");
            klasemenSearchBar.add(cbFilterTurnamen, "w 140::, growx");
            klasemenSearchBar.add(btnCariKlasemen, "shrink 0");
            klasemenSearchBar.add(btnResetKlasemen, "shrink 0");
        } else {
            klasemenSearchBar.setLayout(new MigLayout(
                    "fillx, insets 0, gapx 8, gapy 6", "[0::,grow,fill][pref!][pref!]", "[][][]"));
            klasemenSearchBar.add(txtCariKlasemen, "span 3, w 80::, growx, wrap");
            klasemenSearchBar.add(cbFilterTurnamen, "span 3, w 80::, growx, wrap");
            klasemenSearchBar.add(new JLabel());
            klasemenSearchBar.add(btnCariKlasemen, "shrink 0");
            klasemenSearchBar.add(btnResetKlasemen, "shrink 0");
        }
        klasemenSearchBar.revalidate();
        klasemenSearchBar.repaint();
    }

    private JPanel buildKlasemenBracketTab() {
        ScrollableContentPanel content = new ScrollableContentPanel();
        content.setLayout(new MigLayout("fillx, wrap 1, insets 6 4 12 8, gapy 12, hidemode 3", "[0::,grow,fill]", "[]"));
        content.setOpaque(true);
        content.setBackground(CANVAS_BG);

        JPanel klasemenCard = createArenaCard(new MigLayout(
                "fillx, wrap 1, insets 14 18 16 18, gapy 10, hidemode 3", "[0::,grow,fill]", "[]"));

        klasemenTitleRow.setOpaque(false);
        klasemenTitleBox.setOpaque(false);
        JLabel lblKlasemenTitle = new JLabel("KLASEMEN REGULAR SEASON");
        lblKlasemenTitle.setFont(UiTheme.FONT_PAGE_TITLE.deriveFont(Font.BOLD, 16.5f));
        lblKlasemenTitle.setForeground(TEXT_PRIMARY);
        klasemenTitleBox.add(lblKlasemenTitle, "w 0::, growx");
        klasemenTitleBox.add(lblKlasemenSubtitle, "w 0::, growx");

        txtCariKlasemen.putClientProperty(FlatClientProperties.TEXT_FIELD_SHOW_CLEAR_BUTTON, true);
        cbFilterTurnamen.setPrototypeDisplayValue("Polindra Esports League S1");
        klasemenSearchBar.setOpaque(false);
        klasemenSearchMode = KlasemenSearchMode.WIDE;
        rebuildKlasemenSearchLayout();

        JScrollPane klasemenScroll = createArenaScrollPane(tblKlasemen);
        klasemenTableBox = new JPanel(new BorderLayout());
        klasemenTableBox.setBackground(CARD_BG);
        klasemenTableBox.setMinimumSize(new Dimension(0, 140));
        klasemenTableBox.setBorder(BorderFactory.createEmptyBorder());
        klasemenTableBox.add(klasemenScroll, BorderLayout.CENTER);

        klasemenEmptyNotice = createFormatNoticeStrip(
                "KNOCKOUT SAJA",
                "Turnamen ini berformat Knockout Saja — langsung babak gugur tanpa fase Liga.");
        klasemenEmptyNotice.setVisible(false);

        klasemenCard.add(klasemenTitleRow, "w 0::, growx");
        klasemenCard.add(klasemenSearchBar, "w 0::, growx");
        klasemenCard.add(klasemenTableBox, "w 0::, growx, h 270:310:340");
        klasemenCard.add(klasemenEmptyNotice, "w 0::, growx");

        bracketPanel.setBackground(BRACKET_PANEL_BG);
        bracketCard = new JPanel(new MigLayout("fill, insets 10 12 12 12", "[0::,grow,fill]", "[grow,fill]"));
        bracketCard.setBackground(BRACKET_PANEL_BG);
        bracketCard.setMinimumSize(new Dimension(0, 0));
        bracketCard.putClientProperty(FlatClientProperties.STYLE, BRACKET_CARD_STYLE);
        bracketScroll = new JScrollPane(bracketPanel,
                ScrollPaneConstants.VERTICAL_SCROLLBAR_NEVER,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        bracketScroll.setBorder(BorderFactory.createEmptyBorder());
        bracketScroll.setBackground(BRACKET_PANEL_BG);
        bracketScroll.getViewport().setBackground(BRACKET_PANEL_BG);
        bracketScroll.getHorizontalScrollBar().setUnitIncrement(16);
        styleArenaScrollBar(bracketScroll.getHorizontalScrollBar());
        bracketScroll.setWheelScrollingEnabled(false);
        bracketCard.add(bracketScroll, "w 0::, grow");
        updateBracketContainerSizing();

        bracketEmptyNotice = createFormatNoticeStrip(
                "KLASEMEN SAJA",
                "Turnamen ini berformat Klasemen Saja — tidak memiliki babak Knockout.");
        bracketEmptyNotice.setVisible(false);

        content.add(klasemenCard, "w 0::, growx");
        content.add(bracketCard, "w 0::, growx");
        content.add(bracketEmptyNotice, "w 0::, growx");

        JScrollPane outerScroll = new JScrollPane(content,
                ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        outerScroll.setBorder(BorderFactory.createEmptyBorder());
        outerScroll.setBackground(CANVAS_BG);
        outerScroll.getViewport().setBackground(CANVAS_BG);
        outerScroll.getVerticalScrollBar().setUnitIncrement(20);
        styleArenaScrollBar(outerScroll.getVerticalScrollBar());

        klasemenScroll.addMouseWheelListener(e -> {
            JScrollBar vBar = klasemenScroll.getVerticalScrollBar();
            boolean canScroll = vBar != null && vBar.isVisible() && (
                    (e.getWheelRotation() < 0 && vBar.getValue() > vBar.getMinimum())
                            || (e.getWheelRotation() > 0
                            && vBar.getValue() + vBar.getVisibleAmount() < vBar.getMaximum())
            );
            if (!canScroll) {
                outerScroll.dispatchEvent(SwingUtilities.convertMouseEvent(klasemenScroll, e, outerScroll));
            }
        });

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
        container.setMinimumSize(new Dimension(0, 0));
        container.setOpaque(true);
        container.setBackground(CANVAS_BG);
        container.add(outerScroll, BorderLayout.CENTER);
        return container;
    }

    // ===== Method pembaruan tampilan (dipanggil Controller) =====
    public void setStatus(String message, Color color) {
        String clean = message != null ? message.replaceFirst("^•\\s*", "") : "";
        Color mapped = mapArenaStatusColor(color);
        statusDot.setDotColor(mapped);
        lblStatus.setText(clean);
        lblStatus.setForeground(mapped);
    }

    public void setRefreshEnabled(boolean enabled) {
        btnRefresh.setEnabled(enabled);
    }

    public void setExportPdfEnabled(boolean enabled) {
        btnExportFasePdf.setEnabled(enabled);
        btnExportPertandinganPdf.setEnabled(enabled);
        btnExportKlasemenBracketPdf.setEnabled(enabled);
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
        hoveredFaseRow = -1;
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
        hoveredKlasemenRow = -1;
        klasemenModel.setRowCount(0);
        if (rows != null) {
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
        if (klasemenTableBox != null) {
            klasemenTableBox.revalidate();
            klasemenTableBox.repaint();
        }
    }

    public void setBracketData(PlayoffsBracketPanel.BracketData data) {
        this.currentBracketData = data;
        this.currentBracketEmptyMessage = null;
        bracketPanel.setBracketData(data);
        updateBracketContainerSizing();
    }

    public void showBracketEmpty(String subtitle, String message) {
        this.currentBracketData = new PlayoffsBracketPanel.BracketData(subtitle, null, null, null, null, null);
        this.currentBracketEmptyMessage = message;
        bracketPanel.showEmptyMessage(subtitle, message);
        updateBracketContainerSizing();
    }

    public void setTournamentDisplayMode(boolean showKlasemen, boolean showBracket, boolean singleElimination) {
        this.singleEliminationMode = singleElimination;
        if (klasemenTableBox != null) {
            klasemenTableBox.setVisible(showKlasemen);
        }
        if (klasemenEmptyNotice != null) {
            klasemenEmptyNotice.setVisible(!showKlasemen);
        }
        if (bracketCard != null) {
            bracketCard.setVisible(showBracket);
        }
        if (bracketEmptyNotice != null) {
            bracketEmptyNotice.setVisible(!showBracket);
        }
        updateBracketContainerSizing();
    }

    private void updateBracketContainerSizing() {
        if (bracketScroll == null || bracketCard == null) {
            return;
        }
        Dimension pref = bracketPanel.getPreferredSize();
        int barExtra = 14;
        bracketScroll.setPreferredSize(new Dimension(pref.width, pref.height + barExtra));
        bracketScroll.setMinimumSize(new Dimension(0, pref.height + barExtra));
        bracketCard.revalidate();
        bracketCard.repaint();
        if (bracketCard.getParent() != null) {
            bracketCard.getParent().revalidate();
            bracketCard.getParent().repaint();
        }
    }

    private static JPanel createFormatNoticeStrip(String badgeText, String message) {
        JPanel strip = new JPanel(new MigLayout("fillx, insets 10 14 10 14, gapx 10", "[][grow]", "[]"));
        strip.setBackground(BRACKET_ZONE_BG);
        strip.putClientProperty(FlatClientProperties.STYLE,
                "arc: 10; background: #131C31; border: 1,1,1,1,#263552,1,10");

        JLabel badge = new JLabel(" " + badgeText + " ");
        badge.setOpaque(true);
        badge.setBackground(new Color(0x3B2C12));
        badge.setForeground(ACCENT_GOLD);
        badge.setFont(UiTheme.FONT_SMALL.deriveFont(Font.BOLD, 10.5f));
        badge.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0x78561A)),
                BorderFactory.createEmptyBorder(3, 6, 3, 6)));

        JLabel lbl = new JLabel(message);
        lbl.setFont(UiTheme.FONT_BODY.deriveFont(Font.PLAIN, 12.5f));
        lbl.setForeground(TEXT_BODY);

        strip.add(badge, "shrink 0");
        strip.add(lbl, "growx");
        return strip;
    }

    public void setMatchPaginationState(int pageOneBased, int startRow, int endRow,
                                        boolean hasPrev, boolean hasNext) {
        this.hasPrevMatchPage = hasPrev;
        this.hasNextMatchPage = hasNext;
        String rangeText = endRow > 0
                ? "Menampilkan " + startRow + "-" + endRow
                : "Menampilkan 0 data";
        lblMatchPagination.setText(rangeText + " | Halaman " + Math.max(1, pageOneBased));
        btnMatchPrev.setEnabled(hasPrev);
        btnMatchNext.setEnabled(hasNext);
    }

    public void setMatchPaginationEnabled(boolean enabled) {
        btnMatchPrev.setEnabled(enabled && hasPrevMatchPage);
        btnMatchNext.setEnabled(enabled && hasNextMatchPage);
        btnCariPertandingan.setEnabled(enabled);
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
        form.setOpaque(false);
        form.add(new JLabel("Skor " + safe(entry.getNamaTimA()) + ":"));
        form.add(spA, "growx");
        form.add(new JLabel("Skor " + safe(entry.getNamaTimB()) + ":"));
        form.add(spB, "growx");
        form.add(new JLabel("Status Match:"));
        form.add(cbStatus, "growx");

        int res = JOptionPane.showConfirmDialog(this, form, "Update Skor - " + safe(entry.getKodeMatch()),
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

    public Optional<File> promptSavePdfFile(String defaultFileName) {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Simpan Laporan Kompetisi (PDF)");
        chooser.setFileFilter(new FileNameExtensionFilter("Dokumen PDF (*.pdf)", "pdf"));
        chooser.setSelectedFile(new File(defaultFileName));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return Optional.empty();
        }
        File selected = chooser.getSelectedFile();
        if (!selected.getName().toLowerCase(Locale.ROOT).endsWith(".pdf")) {
            selected = new File(selected.getParentFile(), selected.getName() + ".pdf");
        }
        return Optional.of(selected);
    }

    public void showPdfExportSuccessDialog(File outputFile) {
        int choice = JOptionPane.showConfirmDialog(
                this,
                "Laporan PDF berhasil dibuat:\n" + outputFile.getAbsolutePath()
                        + "\n\nApakah Anda ingin langsung membuka file PDF ini?",
                "Export PDF Berhasil",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.INFORMATION_MESSAGE);
        if (choice == JOptionPane.YES_OPTION) {
            try {
                if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.OPEN)) {
                    Desktop.getDesktop().open(outputFile);
                } else {
                    showInfoDialog("Export PDF Berhasil", "File tersimpan di:\n" + outputFile.getAbsolutePath());
                }
            } catch (IOException | RuntimeException ex) {
                showWarningDialog("Gagal Membuka PDF",
                        "File PDF berhasil disimpan, tetapi gagal dibuka otomatis:\n" + ex.getMessage());
            }
        }
    }

    // ===== Registrasi event & getter nilai filter untuk Controller =====
    public void onRefresh(Runnable action) {
        Objects.requireNonNull(action, "action");
        btnRefresh.addActionListener(e -> action.run());
    }

    public void onExportFasePdf(Runnable action) {
        Objects.requireNonNull(action, "action");
        btnExportFasePdf.addActionListener(e -> action.run());
    }

    public void onExportPertandinganPdf(Runnable action) {
        Objects.requireNonNull(action, "action");
        btnExportPertandinganPdf.addActionListener(e -> action.run());
    }

    public void onExportKlasemenBracketPdf(Runnable action) {
        Objects.requireNonNull(action, "action");
        btnExportKlasemenBracketPdf.addActionListener(e -> action.run());
    }

    public void onUpdateSkor(Runnable action) {
        Objects.requireNonNull(action, "action");
        btnUpdateSkor.addActionListener(e -> action.run());
    }

    public void onStatusFilterChanged(Runnable action) {
        Objects.requireNonNull(action, "action");
        cbFilterStatus.addActionListener(e -> action.run());
    }

    public void onPertandinganSearch(Runnable action) {
        Objects.requireNonNull(action, "action");
        txtCariPertandingan.addActionListener(e -> action.run());
        btnCariPertandingan.addActionListener(e -> action.run());
    }

    public void onPertandinganPrevPage(Runnable action) {
        Objects.requireNonNull(action, "action");
        btnMatchPrev.addActionListener(e -> action.run());
    }

    public void onPertandinganNextPage(Runnable action) {
        Objects.requireNonNull(action, "action");
        btnMatchNext.addActionListener(e -> action.run());
    }

    public String getPertandinganSearchKeyword() {
        return txtCariPertandingan.getText() == null ? "" : txtCariPertandingan.getText().trim();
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

    // ===== Helper Komponen Esports Arena Dark =====
    private static JPanel createArenaCard(LayoutManager layout) {
        JPanel card = new JPanel(layout);
        card.setBackground(CARD_BG);
        card.setMinimumSize(new Dimension(0, 0));
        card.putClientProperty(FlatClientProperties.STYLE, CARD_STYLE);
        return card;
    }

    private static JLabel createSectionTitle(String text) {
        JLabel label = new JLabel(text);
        label.setFont(UiTheme.FONT_SUBTITLE.deriveFont(Font.BOLD, 13f));
        label.setForeground(TEXT_PRIMARY);
        return label;
    }

    private static JLabel createMutedLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(UiTheme.FONT_SMALL);
        label.setForeground(TEXT_MUTED);
        return label;
    }

    private static JLabel createHeroStatusLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(UiTheme.FONT_SMALL.deriveFont(Font.BOLD, 11.5f));
        label.setForeground(STATUS_GREEN);
        return label;
    }

    private static JButton createGoldButton(String text, String tooltip) {
        return createStyledButton(text, GOLD_BTN_STYLE, tooltip);
    }

    private static JButton createSecondaryButton(String text, String tooltip) {
        return createStyledButton(text, SECONDARY_BTN_STYLE, tooltip);
    }

    private static JButton createEmeraldButton(String text, String tooltip) {
        return createStyledButton(text, EMERALD_BTN_STYLE, tooltip);
    }

    private static JButton createStyledButton(String text, String style, String tooltip) {
        JButton button = new JButton(text);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setFocusPainted(false);
        button.setToolTipText(tooltip);
        button.putClientProperty(FlatClientProperties.STYLE, style);
        return button;
    }

    private static JTextField createArenaTextField(String placeholder) {
        JTextField field = new JTextField();
        field.setBackground(INPUT_BG);
        field.setForeground(INPUT_FG);
        field.setCaretColor(ACCENT_GOLD);
        field.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, placeholder);
        field.putClientProperty(FlatClientProperties.STYLE, INPUT_STYLE);
        return field;
    }

    private static <T> JComboBox<T> createArenaComboBox(T[] items) {
        JComboBox<T> combo = new JComboBox<>(items);
        combo.setBackground(INPUT_BG);
        combo.setForeground(INPUT_FG);
        combo.putClientProperty(FlatClientProperties.STYLE, COMBO_STYLE);
        combo.setRenderer(new ArenaComboRenderer());
        return combo;
    }

    private static JScrollPane createArenaScrollPane(JTable table) {
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(CARD_BORDER));
        scroll.setBackground(CARD_BG);
        scroll.getViewport().setBackground(CARD_BG);
        scroll.setMinimumSize(new Dimension(0, 120));
        styleArenaScrollBar(scroll.getVerticalScrollBar());
        styleArenaScrollBar(scroll.getHorizontalScrollBar());
        installResponsiveTableResize(scroll, table);
        return scroll;
    }

    private static void installResponsiveTableResize(JScrollPane scroll, JTable target) {
        TableColumnModel cols = target.getColumnModel();
        int sum = 0;
        for (int i = 0; i < cols.getColumnCount(); i++) {
            sum += Math.max(cols.getColumn(i).getMinWidth(), 56);
        }
        final int totalMinWidth = sum;
        Runnable syncMode = () -> {
            int viewportW = scroll.getViewport().getWidth();
            if (viewportW <= 0) {
                return;
            }
            int desired = viewportW >= totalMinWidth
                    ? JTable.AUTO_RESIZE_SUBSEQUENT_COLUMNS
                    : JTable.AUTO_RESIZE_OFF;
            if (target.getAutoResizeMode() != desired) {
                target.setAutoResizeMode(desired);
                if (desired == JTable.AUTO_RESIZE_OFF) {
                    for (int i = 0; i < cols.getColumnCount(); i++) {
                        TableColumn col = cols.getColumn(i);
                        col.setPreferredWidth(Math.max(col.getPreferredWidth(), col.getMinWidth()));
                    }
                }
                target.revalidate();
                target.repaint();
            }
        };
        scroll.getViewport().addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                syncMode.run();
            }
        });
    }

    private static void styleArenaScrollBar(JScrollBar bar) {
        if (bar != null) {
            bar.setBackground(CANVAS_BG);
            bar.putClientProperty(FlatClientProperties.STYLE, SCROLLBAR_STYLE);
        }
    }

    private static Color mapArenaStatusColor(Color requested) {
        if (UiTheme.SUCCESS.equals(requested)) {
            return STATUS_GREEN;
        }
        if (UiTheme.WARNING.equals(requested) || UiTheme.WARNING_HOVER.equals(requested)) {
            return STATUS_GOLD_TEXT;
        }
        if (UiTheme.DANGER.equals(requested) || UiTheme.DANGER_HOVER.equals(requested)) {
            return STATUS_LIVE_TEXT;
        }
        if (UiTheme.TEXT_MUTED.equals(requested) || UiTheme.TEXT_SUBTLE.equals(requested)) {
            return TEXT_BODY;
        }
        return requested != null ? requested : STATUS_GREEN;
    }

    private static void applyBaseTableStyle(JTable table, int rowHeight, int headerHeight) {
        table.setFillsViewportHeight(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(rowHeight);
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setGridColor(TABLE_DIVIDER);
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setBackground(CARD_BG);
        table.setForeground(TEXT_BODY);
        table.setSelectionBackground(TABLE_SELECTED_BG);
        table.setSelectionForeground(Color.WHITE);

        JTableHeader header = table.getTableHeader();
        header.setReorderingAllowed(false);
        header.setBackground(TABLE_HEADER_BG);
        header.setForeground(TABLE_HEADER_FG);
        header.setPreferredSize(new Dimension(header.getPreferredSize().width, headerHeight));
    }

    // ===== Tabel 1: Fase Kompetisi =====
    private JTable configureFaseTable(JTable table) {
        table.setAutoCreateRowSorter(true);
        applyBaseTableStyle(table, 40, 38);
        table.getTableHeader().setDefaultRenderer(new ArenaHeaderRenderer(col -> switch (col) {
            case 0, 4, 5 -> SwingConstants.CENTER;
            default -> SwingConstants.LEFT;
        }));

        FaseCellRenderer cellRenderer = new FaseCellRenderer();
        FaseStatusRenderer statusRenderer = new FaseStatusRenderer();
        TableColumnModel cols = table.getColumnModel();
        for (int i = 0; i < cols.getColumnCount(); i++) {
            cols.getColumn(i).setCellRenderer(i == 5 ? statusRenderer : cellRenderer);
        }

        cols.getColumn(0).setMinWidth(48);
        cols.getColumn(0).setMaxWidth(60);
        cols.getColumn(0).setPreferredWidth(50);
        cols.getColumn(1).setMinWidth(170);
        cols.getColumn(1).setPreferredWidth(230);
        cols.getColumn(2).setMinWidth(180);
        cols.getColumn(2).setPreferredWidth(240);
        cols.getColumn(3).setMinWidth(95);
        cols.getColumn(3).setPreferredWidth(115);
        cols.getColumn(4).setMinWidth(60);
        cols.getColumn(4).setMaxWidth(80);
        cols.getColumn(4).setPreferredWidth(70);
        cols.getColumn(5).setMinWidth(140);
        cols.getColumn(5).setPreferredWidth(160);

        installHoverListener(table, row -> {
            if (row != hoveredFaseRow) {
                hoveredFaseRow = row;
                table.repaint();
            }
        });
        return table;
    }

    // ===== Tabel 2: Pertandingan & Skor =====
    private JTable configureMatchTable(JTable table) {
        table.setAutoCreateRowSorter(true);
        applyBaseTableStyle(table, 42, 38);
        table.getTableHeader().setDefaultRenderer(new ArenaHeaderRenderer(KompetisiPanel::matchColumnAlignment));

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

        cols.getColumn(6).setMinWidth(145);
        cols.getColumn(6).setPreferredWidth(165);
        cols.getColumn(6).setMaxWidth(195);

        installHoverListener(table, row -> {
            if (row != hoveredMatchRow) {
                hoveredMatchRow = row;
                table.repaint();
            }
        });
        return table;
    }

    // ===== Tabel 3: Klasemen Regular Season =====
    private JTable configureKlasemenTable(JTable table) {
        table.setAutoCreateRowSorter(false);
        applyBaseTableStyle(table, 40, 38);
        table.getTableHeader().setDefaultRenderer(new ArenaHeaderRenderer(
                column -> column == 1 ? SwingConstants.LEFT : SwingConstants.CENTER));

        KlasemenRankRenderer rankRenderer = new KlasemenRankRenderer();
        KlasemenCellRenderer cellRenderer = new KlasemenCellRenderer();
        KlasemenStatusRenderer statusRenderer = new KlasemenStatusRenderer();
        TableColumnModel cols = table.getColumnModel();
        for (int i = 0; i < cols.getColumnCount(); i++) {
            if (i == 0) {
                cols.getColumn(i).setCellRenderer(rankRenderer);
            } else if (i == 6) {
                cols.getColumn(i).setCellRenderer(statusRenderer);
            } else {
                cols.getColumn(i).setCellRenderer(cellRenderer);
            }
        }
        cols.getColumn(0).setMinWidth(56);
        cols.getColumn(0).setPreferredWidth(64);
        cols.getColumn(0).setMaxWidth(76);
        cols.getColumn(1).setMinWidth(180);
        cols.getColumn(1).setPreferredWidth(240);
        cols.getColumn(2).setMinWidth(95);
        cols.getColumn(2).setPreferredWidth(110);
        cols.getColumn(2).setMaxWidth(135);
        cols.getColumn(3).setMinWidth(90);
        cols.getColumn(3).setPreferredWidth(105);
        cols.getColumn(3).setMaxWidth(125);
        cols.getColumn(4).setMinWidth(100);
        cols.getColumn(4).setPreferredWidth(115);
        cols.getColumn(4).setMaxWidth(140);
        cols.getColumn(5).setMinWidth(90);
        cols.getColumn(5).setPreferredWidth(105);
        cols.getColumn(5).setMaxWidth(125);
        cols.getColumn(6).setMinWidth(150);
        cols.getColumn(6).setPreferredWidth(155);
        cols.getColumn(6).setMaxWidth(190);

        installHoverListener(table, row -> {
            if (row != hoveredKlasemenRow) {
                hoveredKlasemenRow = row;
                table.repaint();
            }
        });
        return table;
    }

    private static void installHoverListener(JTable table, java.util.function.IntConsumer onHoverChanged) {
        table.addMouseMotionListener(new MouseMotionAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                onHoverChanged.accept(table.rowAtPoint(e.getPoint()));
            }
        });
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseExited(MouseEvent e) {
                onHoverChanged.accept(-1);
            }
        });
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
            case 2, 4, 6 -> SwingConstants.CENTER;
            case 3 -> SwingConstants.RIGHT;
            default -> SwingConstants.LEFT;
        };
    }

    private static Color arenaRowBackground(boolean isSelected, int viewRow, int hoveredRow) {
        if (isSelected) {
            return TABLE_SELECTED_BG;
        }
        if (viewRow == hoveredRow || viewRow % 2 == 1) {
            return TABLE_ROW_ALT_BG;
        }
        return CARD_BG;
    }

    private static void drawPillBadge(Graphics2D g2, Font font, String text,
                                      BadgePalette palette, int x, int rowHeight) {
        FontMetrics fm = g2.getFontMetrics(font);
        int pillW = fm.stringWidth(text) + 18;
        int pillH = 22;
        int pillY = (rowHeight - pillH) / 2;

        g2.setColor(palette.background());
        g2.fillRoundRect(x, pillY, pillW, pillH, 10, 10);
        g2.setColor(palette.border());
        g2.setStroke(new BasicStroke(1f));
        g2.drawRoundRect(x, pillY, pillW - 1, pillH - 1, 10, 10);

        g2.setFont(font);
        g2.setColor(palette.foreground());
        int textY = pillY + ((pillH - fm.getHeight()) / 2) + fm.getAscent();
        g2.drawString(text, x + 9, textY);
    }

    // ===== Komponen Kustom Hero Banner, Emblem Geometris, & Tab Strip =====
    private static final class ArenaHeroCard extends JPanel {
        private static final long serialVersionUID = 1L;

        private ArenaHeroCard(LayoutManager layout) {
            super(layout);
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int w = getWidth();
                int h = getHeight();
                RoundRectangle2D shape = new RoundRectangle2D.Double(0.5, 0.5, w - 1.0, h - 1.0, 12, 12);

                LinearGradientPaint gradient = new LinearGradientPaint(
                        0f, 0f, Math.max(1f, w), Math.max(1f, h),
                        new float[]{0.0f, 0.55f, 1.0f},
                        new Color[]{HERO_PURPLE_START, HERO_VIOLET_MID, HERO_MAGENTA_END});
                g2.setPaint(gradient);
                g2.fill(shape);

                // Pita diagonal geometris bersih di sisi kanan hero banner
                Shape oldClip = g2.getClip();
                g2.setClip(shape);
                g2.setColor(HERO_RIBBON);
                int[] widths = {42, 18, 56};
                int[] offsets = {w - 310, w - 235, w - 160};
                for (int i = 0; i < offsets.length; i++) {
                    GeneralPath ribbon = new GeneralPath();
                    int x0 = offsets[i];
                    int rw = widths[i];
                    ribbon.moveTo(x0 + 48, 0);
                    ribbon.lineTo(x0 + 48 + rw, 0);
                    ribbon.lineTo(x0 + rw, h);
                    ribbon.lineTo(x0, h);
                    ribbon.closePath();
                    g2.fill(ribbon);
                }
                g2.setClip(oldClip);

                g2.setColor(HERO_BORDER);
                g2.setStroke(new BasicStroke(1f));
                g2.draw(shape);
            } finally {
                g2.dispose();
            }
            super.paintComponent(g);
        }
    }

    /** Emblem piala geometris minimalis tanpa efek kartun. */
    private static final class ArenaTrophyEmblem extends JComponent {
        private static final long serialVersionUID = 1L;

        private ArenaTrophyEmblem() {
            Dimension size = new Dimension(38, 38);
            setPreferredSize(size);
            setMinimumSize(size);
            setMaximumSize(size);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                RoundRectangle2D box = new RoundRectangle2D.Double(0.5, 0.5, 37, 37, 10, 10);
                g2.setColor(new Color(15, 23, 42, 110));
                g2.fill(box);
                g2.setColor(new Color(250, 204, 21, 140));
                g2.draw(box);

                // Siluet piala geometris bersih
                g2.setColor(ACCENT_GOLD);
                g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                GeneralPath cup = new GeneralPath();
                cup.moveTo(12, 11);
                cup.lineTo(26, 11);
                cup.lineTo(24, 19);
                cup.lineTo(19, 22);
                cup.lineTo(14, 19);
                cup.closePath();
                g2.draw(cup);
                g2.drawLine(12, 13, 9, 13);
                g2.drawLine(9, 13, 10, 17);
                g2.drawLine(10, 17, 13, 17);
                g2.drawLine(26, 13, 29, 13);
                g2.drawLine(29, 13, 28, 17);
                g2.drawLine(28, 17, 25, 17);
                g2.drawLine(19, 22, 19, 26);
                g2.drawLine(14, 27, 24, 27);
            } finally {
                g2.dispose();
            }
        }
    }

    private static final class StatusDotIcon extends JComponent {
        private static final long serialVersionUID = 1L;
        private Color dotColor;

        private StatusDotIcon(Color initial) {
            this.dotColor = initial;
            Dimension size = new Dimension(10, 10);
            setPreferredSize(size);
            setMinimumSize(size);
            setMaximumSize(size);
        }

        private void setDotColor(Color dotColor) {
            this.dotColor = dotColor != null ? dotColor : STATUS_GREEN;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(dotColor);
                g2.fillOval(1, 1, 8, 8);
            } finally {
                g2.dispose();
            }
        }
    }

    private final class ArenaTabButton extends JButton {
        private static final long serialVersionUID = 1L;
        private final String tabKey;
        private boolean hovered;

        private ArenaTabButton(String tabKey, String label) {
            super(label);
            this.tabKey = tabKey;
            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setFont(UiTheme.FONT_BODY_BOLD.deriveFont(Font.BOLD, 12.5f));
            setBorder(BorderFactory.createEmptyBorder(7, 16, 8, 16));
            addActionListener(e -> selectTab(tabKey));
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    hovered = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hovered = false;
                    repaint();
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            boolean active = tabKey.equals(activeTabKey);
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                RoundRectangle2D pill = new RoundRectangle2D.Double(
                        0.5, 0.5, getWidth() - 1.0, getHeight() - 1.0, 8, 8);
                if (active) {
                    g2.setColor(TAB_ACTIVE_BG);
                    g2.fill(pill);
                    g2.setColor(ACCENT_GOLD);
                    g2.fillRect(10, getHeight() - 3, getWidth() - 20, 2);
                    setForeground(Color.WHITE);
                } else {
                    if (hovered) {
                        g2.setColor(TAB_HOVER_BG);
                        g2.fill(pill);
                        setForeground(Color.WHITE);
                    } else {
                        setForeground(TABLE_HEADER_FG);
                    }
                }
            } finally {
                g2.dispose();
            }
            super.paintComponent(g);
        }
    }

    // ===== Renderer Tabel Esports Arena Dark =====
    private static final class ArenaComboRenderer extends DefaultListCellRenderer {
        private static final long serialVersionUID = 1L;

        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                      boolean isSelected, boolean cellHasFocus) {
            super.getListCellRendererComponent(list, value, index, isSelected, false);
            setBackground(isSelected ? TABLE_SELECTED_BG : INPUT_BG);
            setForeground(isSelected ? Color.WHITE : INPUT_FG);
            setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
            setOpaque(true);
            return this;
        }
    }

    private static final class ArenaHeaderRenderer extends DefaultTableCellRenderer {
        private static final long serialVersionUID = 1L;
        private final transient java.util.function.IntUnaryOperator alignmentResolver;

        private ArenaHeaderRenderer(java.util.function.IntUnaryOperator alignmentResolver) {
            this.alignmentResolver = alignmentResolver;
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            String headerText = value != null ? String.valueOf(value).toUpperCase(Locale.ROOT) : "";
            super.getTableCellRendererComponent(table, headerText, false, false, row, column);
            setBackground(TABLE_HEADER_BG);
            setForeground(TABLE_HEADER_FG);
            setFont(getFont().deriveFont(Font.BOLD, 11f));
            setHorizontalAlignment(alignmentResolver.applyAsInt(column));
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, CARD_BORDER),
                    BorderFactory.createEmptyBorder(0, 10, 0, 10)
            ));
            setOpaque(true);
            return this;
        }
    }

    private final class FaseCellRenderer extends DefaultTableCellRenderer {
        private static final long serialVersionUID = 1L;

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            super.getTableCellRendererComponent(table, value, isSelected, false, row, column);
            setBackground(arenaRowBackground(isSelected, row, hoveredFaseRow));
            setHorizontalAlignment(column == 0 || column == 4 ? SwingConstants.CENTER : SwingConstants.LEFT);
            setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));

            Font base = table.getFont();
            switch (column) {
                case 0, 2 -> {
                    setForeground(isSelected ? Color.WHITE : TEXT_PRIMARY);
                    setFont(base.deriveFont(Font.BOLD, 13f));
                }
                case 3, 4 -> {
                    setForeground(TEXT_MUTED);
                    setFont(base.deriveFont(Font.PLAIN, 12.5f));
                }
                default -> {
                    setForeground(isSelected ? Color.WHITE : TEXT_BODY);
                    setFont(base.deriveFont(Font.PLAIN, 13f));
                }
            }
            setOpaque(true);
            return this;
        }
    }

    private final class FaseStatusRenderer extends DefaultTableCellRenderer {
        private static final long serialVersionUID = 1L;
        private String statusText = "";

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            super.getTableCellRendererComponent(table, "", isSelected, false, row, column);
            setBackground(arenaRowBackground(isSelected, row, hoveredFaseRow));
            setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
            statusText = value != null ? String.valueOf(value).trim().toUpperCase(Locale.ROOT) : "-";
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

                BadgePalette palette = STATUS_BADGE_PALETTES.getOrDefault(statusText, PALETTE_SCHEDULE);
                Font badgeFont = getFont().deriveFont(Font.BOLD, 10.5f);
                FontMetrics fm = g2.getFontMetrics(badgeFont);
                int pillW = fm.stringWidth(statusText) + 18;
                int startX = Math.max(6, (getWidth() - pillW) / 2);
                drawPillBadge(g2, badgeFont, statusText, palette, startX, getHeight());
            } finally {
                g2.dispose();
            }
        }
    }

    private final class MatchCellRenderer extends DefaultTableCellRenderer {
        private static final long serialVersionUID = 1L;

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            super.getTableCellRendererComponent(table, value, isSelected, false, row, column);
            setBackground(arenaRowBackground(isSelected, row, hoveredMatchRow));
            setHorizontalAlignment(matchColumnAlignment(column));
            setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));

            int modelRow = table.convertRowIndexToModel(row);
            Pertandingan match = (modelRow >= 0 && modelRow < displayedMatches.size())
                    ? displayedMatches.get(modelRow) : null;
            boolean live = match != null && match.isLive();
            boolean winA = match != null && match.isTimAMenang();
            boolean winB = match != null && match.isTimBMenang();

            Font base = table.getFont();
            switch (column) {
                case 0 -> {
                    setForeground(isSelected ? Color.WHITE : TEXT_PRIMARY);
                    setFont(base.deriveFont(Font.BOLD, 12.5f));
                }
                case 3 -> {
                    setForeground(isSelected ? Color.WHITE : (winA ? TEXT_PRIMARY : (winB ? TEXT_MUTED : TEXT_BODY)));
                    setFont(base.deriveFont(winA ? Font.BOLD : Font.PLAIN, 13f));
                }
                case 4 -> {
                    boolean isVs = "vs".equals(String.valueOf(value));
                    setForeground(live ? STATUS_LIVE_TEXT : (isVs ? TEXT_MUTED : TEXT_PRIMARY));
                    setFont(base.deriveFont(isVs ? Font.PLAIN : Font.BOLD, 13f));
                }
                case 5 -> {
                    setForeground(isSelected ? Color.WHITE : (winB ? TEXT_PRIMARY : (winA ? TEXT_MUTED : TEXT_BODY)));
                    setFont(base.deriveFont(winB ? Font.BOLD : Font.PLAIN, 13f));
                }
                default -> {
                    setForeground(TEXT_MUTED);
                    setFont(base.deriveFont(Font.PLAIN, 12.5f));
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

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            super.getTableCellRendererComponent(table, "", isSelected, false, row, column);
            setBackground(arenaRowBackground(isSelected, row, hoveredMatchRow));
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

                BadgePalette palette = STATUS_BADGE_PALETTES.getOrDefault(statusText, PALETTE_SCHEDULE);
                Font badgeFont = getFont().deriveFont(Font.BOLD, 10.5f);
                Font boFont = getFont().deriveFont(Font.BOLD, 10.5f);
                FontMetrics bFm = g2.getFontMetrics(badgeFont);
                FontMetrics fFm = g2.getFontMetrics(boFont);

                int pillW = bFm.stringWidth(statusText) + 18;
                int boW = fFm.stringWidth(formatText);
                int totalW = pillW + 8 + boW;
                int startX = Math.max(6, (getWidth() - totalW) / 2);

                drawPillBadge(g2, badgeFont, statusText, palette, startX, getHeight());

                g2.setFont(boFont);
                g2.setColor(TEXT_MUTED);
                int boY = ((getHeight() - fFm.getHeight()) / 2) + fFm.getAscent();
                g2.drawString(formatText, startX + pillW + 8, boY);
            } finally {
                g2.dispose();
            }
        }
    }

    /** Renderer kolom POS Klasemen: badge angka tajam untuk #1 Gold, #2 Silver, #3 Bronze. */
    private final class KlasemenRankRenderer extends DefaultTableCellRenderer {
        private static final long serialVersionUID = 1L;
        private int rankNumber;
        private String rawRankText = "";

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            super.getTableCellRendererComponent(table, "", isSelected, false, row, column);
            setBackground(arenaRowBackground(isSelected, row, hoveredKlasemenRow));
            rawRankText = value != null ? String.valueOf(value).trim() : "-";
            rankNumber = parseRankNumber(rawRankText);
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

                if (rankNumber >= 1 && rankNumber <= 3) {
                    Color bg = switch (rankNumber) {
                        case 1 -> ACCENT_GOLD;
                        case 2 -> new Color(0xCBD5E1);
                        default -> new Color(0xF59E0B);
                    };
                    int badgeW = 26;
                    int badgeH = 22;
                    int bx = (getWidth() - badgeW) / 2;
                    int by = (getHeight() - badgeH) / 2;

                    g2.setColor(bg);
                    g2.fillRoundRect(bx, by, badgeW, badgeH, 6, 6);

                    String num = String.valueOf(rankNumber);
                    Font font = getFont().deriveFont(Font.BOLD, 11.5f);
                    g2.setFont(font);
                    g2.setColor(new Color(0x0F172A));
                    FontMetrics fm = g2.getFontMetrics();
                    int tx = bx + ((badgeW - fm.stringWidth(num)) / 2);
                    int ty = by + ((badgeH - fm.getHeight()) / 2) + fm.getAscent();
                    g2.drawString(num, tx, ty);
                } else {
                    Font font = getFont().deriveFont(Font.BOLD, 12.5f);
                    g2.setFont(font);
                    g2.setColor(TABLE_HEADER_FG);
                    FontMetrics fm = g2.getFontMetrics();
                    int tx = (getWidth() - fm.stringWidth(rawRankText)) / 2;
                    int ty = ((getHeight() - fm.getHeight()) / 2) + fm.getAscent();
                    g2.drawString(rawRankText, tx, ty);
                }
            } finally {
                g2.dispose();
            }
        }

        private static int parseRankNumber(String text) {
            String digits = text.replace(".", "").trim();
            try {
                return Integer.parseInt(digits);
            } catch (NumberFormatException e) {
                return -1;
            }
        }
    }

    private final class KlasemenCellRenderer extends DefaultTableCellRenderer {
        private static final long serialVersionUID = 1L;

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            super.getTableCellRendererComponent(table, value, isSelected, false, row, column);
            setBackground(arenaRowBackground(isSelected, row, hoveredKlasemenRow));
            setHorizontalAlignment(column == 1 ? SwingConstants.LEFT : SwingConstants.CENTER);
            setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));

            Font base = table.getFont();
            switch (column) {
                case 1, 4 -> {
                    setForeground(isSelected ? Color.WHITE : TEXT_PRIMARY);
                    setFont(base.deriveFont(Font.BOLD, 13f));
                }
                case 2 -> {
                    setForeground(ACCENT_GOLD);
                    setFont(base.deriveFont(Font.BOLD, 13.5f));
                }
                default -> {
                    setForeground(isSelected ? Color.WHITE : TEXT_BODY);
                    setFont(base.deriveFont(Font.PLAIN, 13f));
                }
            }
            setOpaque(true);
            return this;
        }
    }

    private final class KlasemenStatusRenderer extends DefaultTableCellRenderer {
        private static final long serialVersionUID = 1L;
        private String labelText = "";
        private boolean lolosPlayoffs;

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            super.getTableCellRendererComponent(table, "", isSelected, false, row, column);
            setBackground(arenaRowBackground(isSelected, row, hoveredKlasemenRow));
            setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
            labelText = value != null ? String.valueOf(value) : "";
            lolosPlayoffs = STATUS_LOLOS_PLAYOFFS.equals(labelText);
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

                BadgePalette palette = lolosPlayoffs ? PALETTE_SELESAI : PALETTE_LIVE;
                Font badgeFont = getFont().deriveFont(Font.BOLD, 10.5f);
                FontMetrics fm = g2.getFontMetrics(badgeFont);
                int pillW = fm.stringWidth(labelText) + 18;
                int startX = Math.max(6, (getWidth() - pillW) / 2);
                drawPillBadge(g2, badgeFont, labelText, palette, startX, getHeight());
            } finally {
                g2.dispose();
            }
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

    // ===== Esports Arena Dark Playoffs Bracket Painter (3-Layer Elevation) =====
    private void drawArenaBracketBanner(Graphics2D g2, Font baseFont, String subtitle) {
        Font bannerFont = baseFont.deriveFont(Font.BOLD, singleEliminationMode ? 14f : 17.5f);
        g2.setFont(bannerFont);
        FontMetrics fm = g2.getFontMetrics();

        String pillLabel = singleEliminationMode ? "KNOCKOUT • SINGLE ELIMINATION" : "PLAYOFFS";
        int badgeW = fm.stringWidth(pillLabel) + 24;
        int badgeX = 16;
        int badgeY = 14;
        int bannerH = 34;

        g2.setColor(ACCENT_VIOLET);
        g2.fillRoundRect(badgeX, badgeY, badgeW, bannerH, 8, 8);

        g2.setColor(Color.WHITE);
        int textBaseline = badgeY + ((bannerH - fm.getHeight()) / 2) + fm.getAscent();
        g2.drawString(pillLabel, badgeX + 12, textBaseline);

        int subX = badgeX + badgeW + 14;
        if (!singleEliminationMode) {
            int rightX = badgeX + badgeW + 10;
            g2.setColor(TEXT_PRIMARY);
            g2.drawString("BRACKET", rightX, textBaseline);
            subX = rightX + fm.stringWidth("BRACKET") + 14;
        }

        g2.setFont(baseFont.deriveFont(Font.PLAIN, 12.5f));
        g2.setColor(TEXT_BODY);
        FontMetrics subFm = g2.getFontMetrics();
        int subBaseline = badgeY + ((bannerH - subFm.getHeight()) / 2) + subFm.getAscent();
        g2.drawString(subtitle, subX, subBaseline);
    }

    private void drawBracketZoneContainer(Graphics2D g2, Font baseFont,
                                          int x, int y, int w, int h,
                                          String zoneTitle, Color accentColor,
                                          String col1SubLabel, int col1X,
                                          String col2SubLabel, int col2X) {
        RoundRectangle2D zoneShape = new RoundRectangle2D.Double(x, y, w, h, 12, 12);
        g2.setColor(BRACKET_ZONE_BG);
        g2.fill(zoneShape);
        g2.setColor(BRACKET_ZONE_BORDER);
        g2.setStroke(new BasicStroke(1f));
        g2.draw(zoneShape);

        // Aksen garis vertikal 3px di kiri label zona
        int barX = x + 16;
        int barY = y + 12;
        g2.setColor(accentColor);
        g2.fillRoundRect(barX, barY, 3, 14, 2, 2);

        g2.setFont(baseFont.deriveFont(Font.BOLD, 11.5f));
        g2.setColor(TEXT_BODY);
        g2.drawString(zoneTitle, barX + 9, barY + 11);

        // Sub-label kolom kecil di atas kartu
        g2.setFont(baseFont.deriveFont(Font.BOLD, 10f));
        g2.setColor(BRACKET_SUBLABEL_FG);
        int subY = barY + 29;
        g2.drawString(col1SubLabel, col1X + 2, subY);
        g2.drawString(col2SubLabel, col2X + 2, subY);
    }

    private void drawArenaMergeConnector(Graphics2D g2, int startX, int y1, int y2,
                                         int midX, int endX, int targetY,
                                         boolean topDone, boolean bottomDone) {
        g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

        g2.setColor(topDone ? ACCENT_GOLD : BRACKET_CONNECTOR);
        g2.drawLine(startX, y1, midX, y1);
        g2.drawLine(midX, y1, midX, targetY);

        g2.setColor(bottomDone ? ACCENT_GOLD : BRACKET_CONNECTOR);
        g2.drawLine(startX, y2, midX, y2);
        g2.drawLine(midX, y2, midX, targetY);

        boolean eitherDone = topDone || bottomDone;
        g2.setColor(eitherDone ? BRACKET_UPPER_ACCENT : BRACKET_CONNECTOR);
        g2.drawLine(midX, targetY, endX, targetY);

        drawConnectorNode(g2, midX, targetY);
    }

    private void drawArenaStraightConnector(Graphics2D g2, int startX, int startY,
                                            int midX, int endX, int endY, boolean sourceDone) {
        g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(sourceDone ? ACCENT_GOLD : BRACKET_CONNECTOR);
        g2.drawLine(startX, startY, midX, startY);
        g2.drawLine(midX, startY, midX, endY);
        g2.drawLine(midX, endY, endX, endY);

        drawConnectorNode(g2, midX, endY);
    }

    private static void drawConnectorNode(Graphics2D g2, int cx, int cy) {
        g2.setColor(BRACKET_ZONE_BG);
        g2.fillOval(cx - 5, cy - 5, 10, 10);
        g2.setColor(ACCENT_GOLD);
        g2.fillOval(cx - 3, cy - 3, 6, 6);
    }

    private static boolean isSlotFinished(PlayoffsBracketPanel.MatchSlot slot) {
        return slot != null && Pertandingan.STATUS_SELESAI.equalsIgnoreCase(slot.status());
    }

    private void drawArenaBracketCard(Graphics2D g2, Font baseFont, int x, int y, PlayoffsBracketPanel.MatchSlot slot) {
        if (slot == null) {
            return;
        }
        int cardW = 285;
        int infoH = 20;
        int boxH = 68;
        int stripW = 24;

        g2.setFont(baseFont.deriveFont(Font.BOLD, 10.5f));
        g2.setColor(TEXT_BODY);
        String headerLeft = slot.label() + " • BO" + (slot.bestOf() > 0 ? slot.bestOf() : 5);
        g2.drawString(headerLeft, x + 2, y + 14);

        drawArenaBracketStatusBadge(g2, baseFont, x + cardW, y + 1, slot.status());

        int boxY = y + infoH;
        // Drop shadow lembut di bawah kartu agar "terangkat"
        RoundRectangle2D shadowShape = new RoundRectangle2D.Double(x + 1, boxY + 3, cardW, boxH, 10, 10);
        g2.setColor(BRACKET_CARD_SHADOW);
        g2.fill(shadowShape);

        RoundRectangle2D cardShape = new RoundRectangle2D.Double(x, boxY, cardW, boxH, 10, 10);
        g2.setColor(BRACKET_CARD_BG);
        g2.fill(cardShape);

        boolean finished = Pertandingan.STATUS_SELESAI.equalsIgnoreCase(slot.status());
        boolean live = Pertandingan.STATUS_LIVE.equalsIgnoreCase(slot.status());
        boolean winnerA = finished && slot.skorA() > slot.skorB();
        boolean winnerB = finished && slot.skorB() > slot.skorA();

        int rowH = boxH / 2;
        int midY = boxY + rowH;

        Shape oldClip = g2.getClip();
        g2.setClip(cardShape);

        // Highlight baris pemenang + strip emas 3px di tepi kanan
        if (winnerA) {
            g2.setColor(BRACKET_WINNER_ROW_BG);
            g2.fillRect(x + stripW, boxY, cardW - stripW, rowH);
            g2.setColor(ACCENT_GOLD);
            g2.fillRect(x + cardW - 3, boxY, 3, rowH);
        } else if (winnerB) {
            g2.setColor(BRACKET_WINNER_ROW_BG);
            g2.fillRect(x + stripW, midY, cardW - stripW, rowH);
            g2.setColor(ACCENT_GOLD);
            g2.fillRect(x + cardW - 3, midY, 3, rowH);
        }

        // Strip waktu di sisi kiri kartu
        Color stripBg = resolveBracketStripBg(slot.status());
        Color stripFg = resolveBracketStripFg(slot.status());
        g2.setColor(stripBg);
        g2.fillRect(x, boxY, stripW, boxH);
        g2.setColor(BRACKET_ROW_DIVIDER);
        g2.drawLine(x + stripW - 1, boxY, x + stripW - 1, boxY + boxH);
        drawArenaVerticalStripLabel(g2, baseFont, x, boxY, stripW, boxH, slot.timeLabel(), stripFg);

        // Garis highlight tipis di tepi atas kartu
        g2.setColor(BRACKET_CARD_TOP_HIGHLIGHT);
        g2.setStroke(new BasicStroke(1f));
        g2.drawLine(x + stripW, boxY + 1, x + cardW - 2, boxY + 1);

        // Garis pemisah antara Tim A dan Tim B
        g2.setColor(BRACKET_ROW_DIVIDER);
        g2.drawLine(x + stripW, midY, x + cardW, midY);

        g2.setClip(oldClip);

        // Border tegas 1.5px di sekeliling kartu
        g2.setColor(BRACKET_CARD_BORDER);
        g2.setStroke(new BasicStroke(1.5f));
        g2.draw(cardShape);

        drawArenaBracketTeamRow(g2, baseFont, x + stripW, boxY, cardW - stripW - (winnerA ? 3 : 0), rowH,
                slot.teamA(), slot.scoreTextA(), winnerA, finished && !winnerA, live);
        drawArenaBracketTeamRow(g2, baseFont, x + stripW, midY, cardW - stripW - (winnerB ? 3 : 0), rowH,
                slot.teamB(), slot.scoreTextB(), winnerB, finished && !winnerB, live);
    }

    private void drawArenaBracketStatusBadge(Graphics2D g2, Font baseFont, int rightEdge, int topY, String status) {
        String normalized = status != null ? status.toUpperCase(Locale.ROOT) : Pertandingan.STATUS_TERJADWAL;
        BadgePalette palette = STATUS_BADGE_PALETTES.getOrDefault(normalized, PALETTE_SCHEDULE);
        g2.setFont(baseFont.deriveFont(Font.BOLD, 9.5f));
        FontMetrics fm = g2.getFontMetrics();
        int badgeW = fm.stringWidth(normalized) + 14;
        int badgeH = 16;
        int badgeX = rightEdge - badgeW;

        g2.setColor(palette.background());
        g2.fillRoundRect(badgeX, topY, badgeW, badgeH, 6, 6);
        g2.setColor(palette.border());
        g2.setStroke(new BasicStroke(1f));
        g2.drawRoundRect(badgeX, topY, badgeW - 1, badgeH - 1, 6, 6);
        g2.setColor(palette.foreground());
        g2.drawString(normalized, badgeX + 7, topY + 11);
    }

    private void drawArenaVerticalStripLabel(Graphics2D g2, Font baseFont, int x, int y,
                                             int w, int h, String label, Color textColor) {
        String text = label != null && !label.isBlank() ? label : "--:--";
        AffineTransform saved = g2.getTransform();
        g2.setFont(baseFont.deriveFont(Font.BOLD, 9.5f));
        g2.setColor(textColor);
        FontMetrics fm = g2.getFontMetrics();
        int centerX = x + (w / 2);
        int centerY = y + (h / 2);
        g2.rotate(-Math.PI / 2.0, centerX, centerY);
        g2.drawString(text, centerX - (fm.stringWidth(text) / 2), centerY + (fm.getAscent() / 2) - 1);
        g2.setTransform(saved);
    }

    private void drawArenaBracketTeamRow(Graphics2D g2, Font baseFont, int x, int y, int w, int h,
                                         String teamName, String scoreText,
                                         boolean isWinner, boolean isLoser, boolean isLive) {
        boolean placeholder = isBracketPlaceholder(teamName);
        String displayName = teamName != null && !teamName.isBlank() ? teamName : "TBD";

        int monoSize = 24;
        int monoX = x + 8;
        int monoY = y + ((h - monoSize) / 2);
        int paletteIdx = Math.abs(displayName.hashCode()) % BRACKET_MONO_BG.length;

        g2.setColor(placeholder ? BRACKET_MONO_IDLE_BG : BRACKET_MONO_BG[paletteIdx]);
        g2.fillRoundRect(monoX, monoY, monoSize, monoSize, 6, 6);
        g2.setColor(BRACKET_MONO_BORDER);
        g2.setStroke(new BasicStroke(1f));
        g2.drawRoundRect(monoX, monoY, monoSize - 1, monoSize - 1, 6, 6);

        String initials = placeholder ? "?" : buildBracketInitials(displayName);
        g2.setFont(baseFont.deriveFont(Font.BOLD, 9.5f));
        g2.setColor(placeholder ? TABLE_HEADER_FG : BRACKET_MONO_FG[paletteIdx]);
        FontMetrics mFm = g2.getFontMetrics();
        g2.drawString(initials,
                monoX + ((monoSize - mFm.stringWidth(initials)) / 2),
                monoY + ((monoSize - mFm.getHeight()) / 2) + mFm.getAscent());

        // Kotak mini skor di sisi kanan baris
        String score = scoreText != null ? scoreText : "-";
        int scoreBoxW = 24;
        int scoreBoxH = 20;
        int scoreBoxX = x + w - 8 - scoreBoxW;
        int scoreBoxY = y + ((h - scoreBoxH) / 2);

        Color scoreBg = isWinner ? ACCENT_GOLD : BRACKET_SCORE_IDLE_BG;
        Color scoreFg = isWinner ? new Color(0x0F172A)
                : (isLive && !"-".equals(score) ? STATUS_LIVE_TEXT : TABLE_HEADER_FG);
        g2.setColor(scoreBg);
        g2.fillRoundRect(scoreBoxX, scoreBoxY, scoreBoxW, scoreBoxH, 6, 6);
        if (!isWinner) {
            g2.setColor(BRACKET_ROW_DIVIDER);
            g2.setStroke(new BasicStroke(1f));
            g2.drawRoundRect(scoreBoxX, scoreBoxY, scoreBoxW - 1, scoreBoxH - 1, 6, 6);
        }

        g2.setFont(baseFont.deriveFont(Font.BOLD, 12f));
        FontMetrics sFm = g2.getFontMetrics();
        g2.setColor(scoreFg);
        g2.drawString(score,
                scoreBoxX + ((scoreBoxW - sFm.stringWidth(score)) / 2),
                scoreBoxY + ((scoreBoxH - sFm.getHeight()) / 2) + sFm.getAscent());

        int nameX = monoX + monoSize + 8;
        int maxNameW = Math.max(40, scoreBoxX - nameX - 8);
        Font nameFont = placeholder
                ? baseFont.deriveFont(Font.ITALIC, 11.5f)
                : baseFont.deriveFont(isWinner || !isLoser ? Font.BOLD : Font.PLAIN, 12f);
        g2.setFont(nameFont);
        FontMetrics nFm = g2.getFontMetrics();
        Color nameColor = placeholder ? BRACKET_PLACEHOLDER_FG
                : (isWinner ? Color.WHITE : (isLoser ? BRACKET_LOSER_FG : TEXT_BODY));
        g2.setColor(nameColor);

        String clipped = clipBracketText(displayName, nFm, maxNameW);
        int nameBaseline = y + ((h - nFm.getHeight()) / 2) + nFm.getAscent();
        g2.drawString(clipped, nameX, nameBaseline);
    }

    private static Color resolveBracketStripBg(String status) {
        if (Pertandingan.STATUS_LIVE.equalsIgnoreCase(status)) {
            return BRACKET_STRIP_LIVE_BG;
        }
        if (Pertandingan.STATUS_SELESAI.equalsIgnoreCase(status)) {
            return BRACKET_STRIP_SELESAI_BG;
        }
        return BRACKET_STRIP_IDLE_BG;
    }

    private static Color resolveBracketStripFg(String status) {
        if (Pertandingan.STATUS_LIVE.equalsIgnoreCase(status)) {
            return BRACKET_STRIP_LIVE_FG;
        }
        if (Pertandingan.STATUS_SELESAI.equalsIgnoreCase(status)) {
            return BRACKET_STRIP_SELESAI_FG;
        }
        return BRACKET_STRIP_IDLE_FG;
    }

    private static boolean isBracketPlaceholder(String name) {
        if (name == null || name.isBlank() || "-".equals(name.trim())) {
            return true;
        }
        String upper = name.trim().toUpperCase(Locale.ROOT);
        return "TBD".equals(upper) || upper.startsWith("WINNER ") || upper.startsWith("LOSER ");
    }

    private static String buildBracketInitials(String name) {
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

    private static String clipBracketText(String text, FontMetrics fm, int maxWidth) {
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

    private record BadgePalette(Color background, Color foreground, Color border) {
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
