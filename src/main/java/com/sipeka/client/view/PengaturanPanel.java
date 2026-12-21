package com.sipeka.client.view;

import com.formdev.flatlaf.FlatClientProperties;
import com.sipeka.client.model.CabangGame;
import com.sipeka.client.model.PengaturanTurnamen;
import com.sipeka.client.util.UiTheme;
import com.sipeka.client.view.component.ReadOnlyTableModel;
import com.sipeka.client.view.component.SimpleDocumentListener;
import com.sipeka.client.view.component.UiFactory;
import net.miginfocom.swing.MigLayout;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JFormattedTextField;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.JSeparator;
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
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.KeyboardFocusManager;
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
import java.awt.geom.GeneralPath;
import java.awt.geom.RoundRectangle2D;
import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Modul 4 — View Pengaturan Turnamen &amp; WebSocket (MVC):
 * mengusung tampilan "Esports Arena Slate–Violet–Gold" dengan Hero Banner gradasi ungu-violet,
 * tabel ringkas 6 kolom, form 3 sub-bagian kompak muat 1 layar, serta
 * kontrak callback SOLID untuk {@link com.sipeka.client.controller.PengaturanController}.
 */
public class PengaturanPanel extends JPanel {
    private static final long serialVersionUID = 1L;

    private static final String[] COLUMNS = {
            "GAME", "NAMA TURNAMEN", "POIN (W/D/L)", "FORMAT", "TOP PLAYOFF", "WEBSOCKET"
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
    private static final Color SECTION_TITLE_FG = new Color(0xC4B5FD);

    private static final Color ACCENT_GOLD = new Color(0xFACC15);
    private static final Color STATUS_GREEN = new Color(0x22C55E);
    private static final Color STATUS_GOLD_TEXT = new Color(0xFACC15);
    private static final Color STATUS_LIVE_TEXT = new Color(0xFB7185);

    private static final BadgePalette BADGE_DEFAULT_GAME = new BadgePalette(
            new Color(0x27225A), new Color(0xC4B5FD), new Color(0x4C3FA8));
    private static final Map<String, BadgePalette> GAME_BADGE_PALETTES = Map.of(
            "MLBB", BADGE_DEFAULT_GAME,
            "VAL", new BadgePalette(new Color(0x3E1520), new Color(0xFB7185), new Color(0x881337)),
            "PUBGM", new BadgePalette(new Color(0x134E4A), new Color(0x5EEAD4), new Color(0x1D5E4A)),
            "FF", new BadgePalette(new Color(0x3B2C12), new Color(0xFACC15), new Color(0x78561A)),
            "EFB", new BadgePalette(new Color(0x1E3A8A), new Color(0x93C5FD), new Color(0x2563EB))
    );
    private static final Color BADGE_PLAYOFF_BG = new Color(0x10382C);
    private static final Color BADGE_PLAYOFF_FG = new Color(0x34D399);
    private static final Color BADGE_PLAYOFF_BORDER = new Color(0x1D5E4A);

    private static final String CARD_STYLE = "arc: 12; background: #192338; border: 1,1,1,1,#263552,1,12";
    private static final String GOLD_BTN_STYLE =
            "arc: 8; background: #FACC15; foreground: #0F172A; "
                    + "hoverBackground: #EAB308; pressedBackground: #CA8A04; "
                    + "disabledBackground: #334155; disabledText: #64748B; "
                    + "borderWidth: 0; focusWidth: 0; font: bold; margin: 6,14,6,14";
    private static final String EMERALD_BTN_STYLE =
            "arc: 8; background: #12352C; foreground: #34D399; "
                    + "hoverBackground: #174539; pressedBackground: #0F2D25; "
                    + "borderColor: #1F6E58; disabledBackground: #192338; "
                    + "disabledText: #64748B; disabledBorderColor: #263552; "
                    + "borderWidth: 1; focusWidth: 0; font: bold; margin: 6,14,6,14";
    private static final String SECONDARY_BTN_STYLE =
            "arc: 8; background: #24324D; foreground: #F1F5F9; "
                    + "hoverBackground: #2F4063; pressedBackground: #1E293B; "
                    + "borderColor: #36496E; disabledBackground: #192338; "
                    + "disabledText: #64748B; disabledBorderColor: #263552; "
                    + "borderWidth: 1; focusWidth: 0; font: bold; margin: 6,14,6,14";
    private static final String DANGER_BTN_STYLE =
            "arc: 8; background: #35141E; foreground: #F87171; "
                    + "hoverBackground: #471A28; pressedBackground: #290E16; "
                    + "borderColor: #7F1D1D; disabledBackground: #192338; "
                    + "disabledText: #64748B; disabledBorderColor: #263552; "
                    + "borderWidth: 1; focusWidth: 0; font: bold; margin: 6,14,6,14";
    private static final String INPUT_STYLE =
            "arc: 8; background: #131C2E; foreground: #F1F5F9; placeholderForeground: #64748B; "
                    + "borderColor: #2B3B5B; focusedBorderColor: #A855F7; "
                    + "borderWidth: 1; focusWidth: 1; focusColor: #A855F7; margin: 5,10,5,10";
    private static final String COMBO_STYLE =
            "arc: 8; background: #131C2E; foreground: #F1F5F9; "
                    + "buttonBackground: #192338; buttonArrowColor: #94A3B8; "
                    + "borderColor: #2B3B5B; focusedBorderColor: #A855F7; "
                    + "borderWidth: 1; focusWidth: 1; focusColor: #A855F7; padding: 5,10,5,10";
    private static final String SPINNER_STYLE =
            "arc: 8; background: #131C2E; foreground: #F1F5F9; "
                    + "buttonBackground: #192338; buttonArrowColor: #94A3B8; "
                    + "borderColor: #2B3B5B; focusedBorderColor: #A855F7; "
                    + "borderWidth: 1; focusWidth: 1; focusColor: #A855F7";
    private static final String SCROLLBAR_STYLE =
            "background: #111827; track: #111827; thumb: #334155; "
                    + "hoverThumbColor: #475569; pressedThumbColor: #6D28D9";

    private final StatusDotIcon statusDot = new StatusDotIcon(STATUS_GREEN);
    private final JLabel lblStatus = createHeroStatusLabel("Memuat pengaturan turnamen...");
    private final JButton btnExportPdf = createEmeraldButton("Export PDF", "Cetak laporan konfigurasi turnamen ke PDF");
    private final JButton btnRefresh = createGoldButton("Muat Ulang Data", "Segarkan data terbaru dari server");
    private final JButton btnReset = createSecondaryButton("Mode Tambah Baru", "Kosongkan form untuk menambah turnamen baru");
    private final JButton btnHapus = createDangerButton("Hapus", "Hapus pengaturan turnamen yang dipilih");
    private final JButton btnSimpan = createGoldButton("Simpan Baru", "Simpan pengaturan turnamen ini");

    private int hoveredRow = -1;
    private final ReadOnlyTableModel tableModel = new ReadOnlyTableModel(COLUMNS);
    private final JTable table = configureTable(new JTable(tableModel));

    private final JTextField txtNamaTurnamen = createArenaTextField("Nama turnamen...");
    private final JComboBox<CabangGame> cmbGame = createArenaComboBox();
    private final JComboBox<PengaturanTurnamen.FormatTurnamen> cmbFormatTurnamen =
            createArenaComboBox(PengaturanTurnamen.FormatTurnamen.values());
    private final JComboBox<PengaturanTurnamen.SistemEliminasi> cmbSistemEliminasi =
            createArenaComboBox(PengaturanTurnamen.SistemEliminasi.values());
    private final JLabel lblFormatHint = createFormatHintLabel(
            PengaturanTurnamen.FormatTurnamen.LIGA_KNOCKOUT.description());
    private final JSpinner spPoinMenang = createArenaSpinner(new SpinnerNumberModel(3, 0, 10, 1));
    private final JSpinner spPoinSeri = createArenaSpinner(new SpinnerNumberModel(1, 0, 10, 1));
    private final JSpinner spPoinKalah = createArenaSpinner(new SpinnerNumberModel(0, 0, 10, 1));
    private final JSpinner spBoLiga = createArenaSpinner(new SpinnerNumberModel(3, 0, 9, 1));
    private final JSpinner spBoPlayoff = createArenaSpinner(new SpinnerNumberModel(5, 0, 9, 1));
    private final JSpinner spTopPlayoff = createArenaSpinner(new SpinnerNumberModel(4, 0, 16, 1));
    private final JTextField txtWsHost = createArenaTextField("127.0.0.1");
    private final JSpinner spWsPort = new JSpinner(new SpinnerNumberModel(3000, 1024, 65535, 1));

    private enum FormLayoutMode {
        WIDE,
        MEDIUM,
        NARROW
    }

    private final ArenaConfigEmblem heroEmblem = new ArenaConfigEmblem();
    private final JPanel heroTitleBox = new JPanel(new MigLayout("wrap 1, insets 0, gapy 1", "[0::, grow, fill]"));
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
    private final JLabel heroModuleTag = new JLabel("ARENA CONFIG • RULES & WEBSOCKET");

    private JPanel formCard;
    private final JPanel infoFields = new JPanel();
    private final JPanel formatRow = new JPanel();
    private final JPanel ruleFields = new JPanel();
    private final JPanel wsFields = new JPanel();
    private final JPanel formActions = new JPanel();

    private JScrollPane tableScroll;
    private boolean editMode;
    private boolean suppressFormEvents;
    private boolean suppressSelectionSync;
    private boolean formDirty;
    private boolean compactHeroMode;
    private FormLayoutMode formLayoutMode = FormLayoutMode.WIDE;

    public PengaturanPanel() {
        initializeUI();
    }

    private void initializeUI() {
        spWsPort.setEditor(new JSpinner.NumberEditor(spWsPort, "#"));
        styleArenaSpinner(spWsPort);
        btnHapus.setEnabled(false);
        cmbFormatTurnamen.setSelectedItem(PengaturanTurnamen.FormatTurnamen.LIGA_KNOCKOUT);
        cmbSistemEliminasi.setSelectedItem(PengaturanTurnamen.SistemEliminasi.DOUBLE);
        applyFormatFieldState();
        installFormDirtyTracking();

        ScrollableContentPanel content = new ScrollableContentPanel();
        content.setLayout(new MigLayout("fillx, wrap 1, insets 8 14 8 14, gapy 6", "[0::,grow,fill]", "[][][]"));
        content.setOpaque(true);
        content.setBackground(CANVAS_BG);
        content.add(buildHeroBannerCard(), "w 0::, growx");
        content.add(buildTableCard(), "w 0::, growx");
        content.add(buildFormCard(), "w 0::, growx");

        JScrollPane outerScroll = new JScrollPane(content,
                ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        outerScroll.setBorder(BorderFactory.createEmptyBorder());
        outerScroll.setBackground(CANVAS_BG);
        outerScroll.getViewport().setBackground(CANVAS_BG);
        outerScroll.getVerticalScrollBar().setUnitIncrement(20);
        styleArenaScrollBar(outerScroll.getVerticalScrollBar());

        if (tableScroll != null) {
            installResponsiveTableResize(tableScroll, table);
            tableScroll.addMouseWheelListener(e -> {
                JScrollBar vBar = tableScroll.getVerticalScrollBar();
                boolean canScroll = vBar != null && vBar.isVisible() && (
                        (e.getWheelRotation() < 0 && vBar.getValue() > vBar.getMinimum())
                                || (e.getWheelRotation() > 0
                                && vBar.getValue() + vBar.getVisibleAmount() < vBar.getMaximum())
                );
                if (!canScroll) {
                    outerScroll.dispatchEvent(SwingUtilities.convertMouseEvent(tableScroll, e, outerScroll));
                }
            });
        }

        outerScroll.getViewport().addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                applyResponsiveBreakpoints(outerScroll.getViewport().getWidth());
            }
        });

        setMinimumSize(new Dimension(0, 0));
        setLayout(new BorderLayout());
        setOpaque(true);
        setBackground(CANVAS_BG);
        add(outerScroll, BorderLayout.CENTER);
    }

    private void applyResponsiveBreakpoints(int availableWidth) {
        if (availableWidth <= 0) {
            return;
        }
        boolean nextCompactHero = availableWidth < 820;
        if (nextCompactHero != compactHeroMode) {
            compactHeroMode = nextCompactHero;
            rebuildHeroLayout();
        }
        FormLayoutMode nextFormMode = availableWidth >= 860
                ? FormLayoutMode.WIDE
                : (availableWidth >= 580 ? FormLayoutMode.MEDIUM : FormLayoutMode.NARROW);
        if (nextFormMode != formLayoutMode) {
            formLayoutMode = nextFormMode;
            rebuildFormSectionsLayout();
        }
    }

    private JPanel buildHeroBannerCard() {
        ArenaHeroCard hero = new ArenaHeroCard(new MigLayout("fillx, wrap 1, insets 0, gapy 0", "[0::,grow,fill]", "[][]"));

        heroTitleBox.setOpaque(false);
        JLabel title = new JLabel("PENGATURAN TURNAMEN & WEBSOCKET");
        title.setFont(UiTheme.FONT_SECTION_TITLE.deriveFont(Font.BOLD, 16f));
        title.setForeground(Color.WHITE);

        JLabel subtitle = new JLabel("Konfigurasi aturan poin, format Best-Of, slot playoffs, dan server real-time");
        subtitle.setFont(UiTheme.FONT_SMALL.deriveFont(Font.PLAIN, 11.5f));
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
            heroTopRow.setLayout(new MigLayout("fillx, insets 10 14 8 14, gapx 10, gapy 8", "[][0::,grow,fill]", "[][]"));
            heroTopRow.add(heroEmblem, "aligny center, shrink 0");
            heroTopRow.add(heroTitleBox, "w 0::, growx, wrap");
            JPanel btnRow = new JPanel(new MigLayout("insets 0, gapx 8", "[pref!][pref!]", "[]"));
            btnRow.setOpaque(false);
            btnRow.add(btnExportPdf);
            btnRow.add(btnRefresh);
            heroTopRow.add(btnRow, "span 2, alignx left");

            heroStrip.setLayout(new MigLayout("fillx, insets 5 14 6 14, gapx 8, gapy 3", "[][0::,grow,fill]", "[][]"));
            heroStrip.add(statusDot, "aligny center, shrink 0");
            heroStrip.add(lblStatus, "w 0::, growx, wrap");
            heroStrip.add(heroModuleTag, "span 2, w 0::");
        } else {
            heroTopRow.setLayout(new MigLayout("fillx, insets 10 16 8 16, gapx 12", "[][0::,grow,fill][pref!][pref!]", "[]"));
            heroTopRow.add(heroEmblem, "aligny center, shrink 0");
            heroTopRow.add(heroTitleBox, "w 0::, growx");
            heroTopRow.add(btnExportPdf, "aligny center, shrink 0");
            heroTopRow.add(btnRefresh, "aligny center, shrink 0");

            heroStrip.setLayout(new MigLayout("fillx, insets 5 16 6 16, gapx 8", "[][0::,grow,fill][pref!]", "[]"));
            heroStrip.add(statusDot, "aligny center, shrink 0");
            heroStrip.add(lblStatus, "w 0::, growx");
            heroStrip.add(heroModuleTag, "shrink 0");
        }
        heroTopRow.revalidate();
        heroTopRow.repaint();
        heroStrip.revalidate();
        heroStrip.repaint();
    }

    private JPanel buildTableCard() {
        JPanel card = createArenaCard(new MigLayout("fillx, wrap 1, insets 8 14 8 14, gapy 4", "[0::,grow,fill]", "[][]"));
        card.add(createCardTitle("KONFIGURASI TURNAMEN AKTIF (KLIK BARIS UNTUK MENYUNTING)"), "w 0::, growx");

        tableScroll = new JScrollPane(table);
        tableScroll.setBorder(BorderFactory.createLineBorder(CARD_BORDER));
        tableScroll.setBackground(CARD_BG);
        tableScroll.getViewport().setBackground(CARD_BG);
        tableScroll.setMinimumSize(new Dimension(0, 145));
        styleArenaScrollBar(tableScroll.getVerticalScrollBar());
        styleArenaScrollBar(tableScroll.getHorizontalScrollBar());
        // Kompak untuk 4-5 baris agar dari Hero Banner atas hingga Simpan Perubahan muat utuh di 1 layar
        card.add(tableScroll, "w 0::, growx, h 145:165:180");
        return card;
    }

    private JPanel buildFormCard() {
        formCard = createArenaCard(new MigLayout("fillx, wrap 1, insets 8 14 8 14, gapy 4", "[0::,grow,fill]", "[][][][][]"));
        formCard.add(createCardTitle("DETAIL PENGATURAN TURNAMEN"), "w 0::, growx");

        infoFields.setOpaque(false);
        formatRow.setOpaque(false);
        ruleFields.setOpaque(false);
        wsFields.setOpaque(false);
        formActions.setOpaque(false);

        cmbGame.setPrototypeDisplayValue(new CabangGame(0, "Mobile Legends", "MLBB", 5, null));

        formCard.add(buildInfoSection(), "w 0::, growx");
        formCard.add(buildRulesSection(), "w 0::, growx");
        formCard.add(buildWebSocketSection(), "w 0::, growx");
        formCard.add(formActions, "w 0::, growx");

        formLayoutMode = FormLayoutMode.WIDE;
        rebuildFormSectionsLayout();
        return formCard;
    }

    private JPanel buildInfoSection() {
        JPanel section = createSectionPanel("Informasi Turnamen");
        section.add(infoFields, "w 0::, growx");
        return section;
    }

    private JPanel buildRulesSection() {
        JPanel section = createSectionPanel("Aturan Poin & Format");
        section.add(formatRow, "w 0::, growx");
        section.add(ruleFields, "w 0::, growx");
        return section;
    }

    private JPanel buildWebSocketSection() {
        JPanel section = createSectionPanel("Konfigurasi Server WebSocket");
        section.add(wsFields, "w 0::, growx");
        return section;
    }

    private void rebuildFormSectionsLayout() {
        infoFields.removeAll();
        formatRow.removeAll();
        ruleFields.removeAll();
        wsFields.removeAll();
        formActions.removeAll();

        if (formLayoutMode == FormLayoutMode.NARROW) {
            infoFields.setLayout(new MigLayout("fillx, wrap 1, insets 0, gapy 2", "[0::,grow,fill]", "[]"));
            infoFields.add(createFieldLabel("Nama Turnamen"));
            infoFields.add(txtNamaTurnamen, "w 70::, growx");
            infoFields.add(createFieldLabel("Game"));
            infoFields.add(cmbGame, "w 70::, growx");

            formatRow.setLayout(new MigLayout("fillx, wrap 1, insets 0, gapy 2", "[0::,grow,fill]", "[]"));
            formatRow.add(createFieldLabel("Format Turnamen"));
            formatRow.add(cmbFormatTurnamen, "w 70::, growx");
            formatRow.add(createFieldLabel("Sistem Eliminasi"));
            formatRow.add(cmbSistemEliminasi, "w 70::, growx");
            formatRow.add(lblFormatHint, "w 0::, growx");

            ruleFields.setLayout(new MigLayout("fillx, wrap 1, insets 2 0 0 0, gapy 2", "[0::,grow,fill]", "[]"));
            ruleFields.add(createFieldLabel("Poin Menang"));
            ruleFields.add(spPoinMenang, "w 70::, growx");
            ruleFields.add(createFieldLabel("Poin Seri"));
            ruleFields.add(spPoinSeri, "w 70::, growx");
            ruleFields.add(createFieldLabel("Poin Kalah"));
            ruleFields.add(spPoinKalah, "w 70::, growx");
            ruleFields.add(createFieldLabel("BO Liga"));
            ruleFields.add(spBoLiga, "w 70::, growx");
            ruleFields.add(createFieldLabel("BO Playoff"));
            ruleFields.add(spBoPlayoff, "w 70::, growx");
            ruleFields.add(createFieldLabel("Top Lolos Playoff"));
            ruleFields.add(spTopPlayoff, "w 70::, growx");

            wsFields.setLayout(new MigLayout("fillx, wrap 1, insets 0, gapy 2", "[0::,grow,fill]", "[]"));
            wsFields.add(createFieldLabel("WS Host"));
            wsFields.add(txtWsHost, "w 70::, growx");
            wsFields.add(createFieldLabel("WS Port"));
            wsFields.add(spWsPort, "w 70::, growx");

            formActions.setLayout(new MigLayout("fillx, insets 4 0 0 0, gapx 8, gapy 6", "[0::,grow,fill][pref!]", "[][]"));
            formActions.add(btnReset, "w 70::, growx");
            formActions.add(btnHapus, "shrink 0, wrap");
            formActions.add(btnSimpan, "span 2, w 70::, growx");
        } else if (formLayoutMode == FormLayoutMode.MEDIUM) {
            infoFields.setLayout(new MigLayout(
                    "fillx, insets 0, gapx 12, gapy 2", "[0::,grow,fill][180:220:260]", "[][]"));
            infoFields.add(createFieldLabel("Nama Turnamen"));
            infoFields.add(createFieldLabel("Game"), "wrap");
            infoFields.add(txtNamaTurnamen, "w 70::, growx");
            infoFields.add(cmbGame, "w 70::, growx");

            formatRow.setLayout(new MigLayout(
                    "fillx, insets 0, gapx 12, gapy 2", "[0::,grow,fill][0::,grow,fill]", "[][][]"));
            formatRow.add(createFieldLabel("Format Turnamen"));
            formatRow.add(createFieldLabel("Sistem Eliminasi"), "wrap");
            formatRow.add(cmbFormatTurnamen, "w 70::, growx");
            formatRow.add(cmbSistemEliminasi, "w 70::, growx, wrap");
            formatRow.add(lblFormatHint, "span 2, w 0::, growx");

            ruleFields.setLayout(new MigLayout(
                    "fillx, insets 2 0 0 0, gapx 12, gapy 2",
                    "[0::,grow,fill,sg rule2][0::,grow,fill,sg rule2]", "[][][][][][]"));
            ruleFields.add(createFieldLabel("Poin Menang"));
            ruleFields.add(createFieldLabel("Poin Seri"), "wrap");
            ruleFields.add(spPoinMenang, "w 70::, growx");
            ruleFields.add(spPoinSeri, "w 70::, growx, wrap 3");

            ruleFields.add(createFieldLabel("Poin Kalah"));
            ruleFields.add(createFieldLabel("BO Liga"), "wrap");
            ruleFields.add(spPoinKalah, "w 70::, growx");
            ruleFields.add(spBoLiga, "w 70::, growx, wrap 3");

            ruleFields.add(createFieldLabel("BO Playoff"));
            ruleFields.add(createFieldLabel("Top Lolos Playoff"), "wrap");
            ruleFields.add(spBoPlayoff, "w 70::, growx");
            ruleFields.add(spTopPlayoff, "w 70::, growx");

            wsFields.setLayout(new MigLayout(
                    "fillx, insets 0, gapx 12, gapy 2", "[0::,grow,fill][140:170:200]", "[][]"));
            wsFields.add(createFieldLabel("WS Host"));
            wsFields.add(createFieldLabel("WS Port"), "wrap");
            wsFields.add(txtWsHost, "w 70::, growx");
            wsFields.add(spWsPort, "w 70::, growx");

            formActions.setLayout(new MigLayout("fillx, insets 3 0 0 0, gapx 8", "[0::,grow][pref!][pref!][pref!]", "[]"));
            formActions.add(new JLabel());
            formActions.add(btnReset, "shrink 0");
            formActions.add(btnHapus, "shrink 0");
            formActions.add(btnSimpan, "shrink 0");
        } else {
            infoFields.setLayout(new MigLayout(
                    "fillx, insets 0, gapx 12, gapy 2", "[0::,grow,fill][220:250:280]", "[][]"));
            infoFields.add(createFieldLabel("Nama Turnamen"));
            infoFields.add(createFieldLabel("Game"), "wrap");
            infoFields.add(txtNamaTurnamen, "w 70::, growx");
            infoFields.add(cmbGame, "w 70::, growx");

            formatRow.setLayout(new MigLayout(
                    "fillx, insets 0, gapx 12, gapy 2", "[0::,grow,fill][0::,grow,fill]", "[][][]"));
            formatRow.add(createFieldLabel("Format Turnamen"));
            formatRow.add(createFieldLabel("Sistem Eliminasi"), "wrap");
            formatRow.add(cmbFormatTurnamen, "w 70::, growx");
            formatRow.add(cmbSistemEliminasi, "w 70::, growx, wrap");
            formatRow.add(lblFormatHint, "span 2, w 0::, growx");

            ruleFields.setLayout(new MigLayout(
                    "fillx, insets 2 0 0 0, gapx 14, gapy 2",
                    "[0::,grow,fill,sg rule3][0::,grow,fill,sg rule3][0::,grow,fill,sg rule3]",
                    "[][][][]"));
            ruleFields.add(createFieldLabel("Poin Menang"));
            ruleFields.add(createFieldLabel("Poin Seri"));
            ruleFields.add(createFieldLabel("Poin Kalah"), "wrap");
            ruleFields.add(spPoinMenang, "w 70::, growx");
            ruleFields.add(spPoinSeri, "w 70::, growx");
            ruleFields.add(spPoinKalah, "w 70::, growx, wrap 3");

            ruleFields.add(createFieldLabel("BO Liga"));
            ruleFields.add(createFieldLabel("BO Playoff"));
            ruleFields.add(createFieldLabel("Top Lolos Playoff"), "wrap");
            ruleFields.add(spBoLiga, "w 70::, growx");
            ruleFields.add(spBoPlayoff, "w 70::, growx");
            ruleFields.add(spTopPlayoff, "w 70::, growx");

            wsFields.setLayout(new MigLayout(
                    "fillx, insets 0, gapx 14, gapy 2", "[0::,grow,fill][180!]", "[][]"));
            wsFields.add(createFieldLabel("WS Host"));
            wsFields.add(createFieldLabel("WS Port"), "wrap");
            wsFields.add(txtWsHost, "w 70::, growx");
            wsFields.add(spWsPort, "w 70::, growx");

            formActions.setLayout(new MigLayout("fillx, insets 2 0 0 0, gapx 8", "[0::,grow][pref!][pref!][pref!]", "[]"));
            formActions.add(new JLabel());
            formActions.add(btnReset, "shrink 0");
            formActions.add(btnHapus, "shrink 0");
            formActions.add(btnSimpan, "shrink 0");
        }

        if (formCard != null) {
            formCard.revalidate();
            formCard.repaint();
        }
    }

    private static JPanel createSectionPanel(String title) {
        JPanel section = new JPanel(new MigLayout("fillx, wrap 1, insets 2 0 0 0, gapy 2", "[grow,fill]", "[][]"));
        section.setOpaque(false);

        JPanel header = new JPanel(new MigLayout("fillx, insets 0, gapx 10", "[][grow,fill]", "[center]"));
        header.setOpaque(false);
        JLabel lbl = new JLabel(title.toUpperCase(Locale.ROOT));
        lbl.setFont(lbl.getFont().deriveFont(Font.BOLD, 11f));
        lbl.setForeground(SECTION_TITLE_FG);
        JSeparator separator = new JSeparator();
        separator.setForeground(CARD_BORDER);
        separator.setBackground(CARD_BORDER);
        header.add(lbl);
        header.add(separator, "growx");

        section.add(header, "growx");
        return section;
    }

    private static JLabel createCardTitle(String text) {
        JLabel label = new JLabel(text);
        label.setFont(UiTheme.FONT_SUBTITLE.deriveFont(Font.BOLD, 12.5f));
        label.setForeground(TEXT_PRIMARY);
        return label;
    }

    private static JLabel createFieldLabel(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(lbl.getFont().deriveFont(Font.PLAIN, 11.5f));
        lbl.setForeground(TEXT_BODY);
        return lbl;
    }

    private static JLabel createHeroStatusLabel(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(UiTheme.FONT_SMALL.deriveFont(Font.BOLD, 11.5f));
        lbl.setForeground(STATUS_GREEN);
        return lbl;
    }

    private static JLabel createFormatHintLabel(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(UiTheme.FONT_SMALL.deriveFont(Font.ITALIC, 11f));
        lbl.setForeground(ACCENT_GOLD);
        return lbl;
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
        btnExportPdf.setEnabled(enabled);
    }

    public void setSimpanEnabled(boolean enabled) {
        btnSimpan.setEnabled(enabled);
        btnHapus.setEnabled(enabled && editMode);
    }

    public void setEditMode(boolean editMode) {
        this.editMode = editMode;
        btnSimpan.setText(editMode ? "Simpan Perubahan" : "Simpan Baru");
        btnHapus.setEnabled(editMode && btnSimpan.isEnabled());
    }

    public void setGameOptions(List<CabangGame> games) {
        suppressFormEvents = true;
        try {
            CabangGame previous = getSelectedGame();
            cmbGame.removeAllItems();
            if (games != null) {
                for (CabangGame game : games) {
                    if (game != null) {
                        cmbGame.addItem(game);
                    }
                }
            }
            if (previous != null) {
                UiFactory.selectById(cmbGame, previous.getId());
            }
        } finally {
            suppressFormEvents = false;
        }
    }

    public void selectGameById(int idGame) {
        suppressFormEvents = true;
        try {
            UiFactory.selectById(cmbGame, idGame);
        } finally {
            suppressFormEvents = false;
        }
    }

    public void setPengaturanList(List<PengaturanTurnamen> list) {
        hoveredRow = -1;
        tableModel.setRowCount(0);
        if (list != null) {
            for (PengaturanTurnamen p : list) {
                tableModel.addRow(toRow(p));
            }
        }
        if (tableModel.getRowCount() > 0) {
            table.setRowSelectionInterval(0, 0);
        }
    }

    /** Memperbarui baris tabel saat event real-time tanpa menimpa isian form yang sedang diketik user. */
    public void setPengaturanListPreservingSelection(List<PengaturanTurnamen> list, Integer selectedId) {
        suppressSelectionSync = true;
        try {
            hoveredRow = -1;
            tableModel.setRowCount(0);
            int targetModelRow = -1;
            if (list != null) {
                for (int i = 0; i < list.size(); i++) {
                    PengaturanTurnamen p = list.get(i);
                    tableModel.addRow(toRow(p));
                    if (selectedId != null && p.getId() == selectedId) {
                        targetModelRow = i;
                    }
                }
            }
            if (targetModelRow >= 0 && targetModelRow < table.getRowCount()) {
                int viewRow = table.convertRowIndexToView(targetModelRow);
                if (viewRow >= 0) {
                    table.setRowSelectionInterval(viewRow, viewRow);
                }
            } else {
                table.clearSelection();
            }
        } finally {
            suppressSelectionSync = false;
        }
    }

    public boolean isFormEditingInProgress() {
        if (formDirty) {
            return true;
        }
        Component focusOwner = KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner();
        return focusOwner != null && formCard != null && SwingUtilities.isDescendingFrom(focusOwner, formCard);
    }

    public void clearFormDirty() {
        formDirty = false;
    }

    private void installFormDirtyTracking() {
        txtNamaTurnamen.getDocument().addDocumentListener((SimpleDocumentListener) e -> markFormDirtyIfUser());
        txtWsHost.getDocument().addDocumentListener((SimpleDocumentListener) e -> markFormDirtyIfUser());
        cmbGame.addActionListener(e -> markFormDirtyIfUser());
        cmbFormatTurnamen.addActionListener(e -> markFormDirtyIfUser());
        cmbSistemEliminasi.addActionListener(e -> markFormDirtyIfUser());
        for (JSpinner sp : new JSpinner[]{
                spPoinMenang, spPoinSeri, spPoinKalah, spBoLiga, spBoPlayoff, spTopPlayoff, spWsPort}) {
            sp.addChangeListener(e -> markFormDirtyIfUser());
        }
    }

    private void markFormDirtyIfUser() {
        if (!suppressFormEvents) {
            formDirty = true;
        }
    }

    public void updateTableRow(int modelRow, PengaturanTurnamen p) {
        Object[] row = toRow(p);
        for (int col = 0; col < row.length; col++) {
            tableModel.setValueAt(row[col], modelRow, col);
        }
    }

    private static Object[] toRow(PengaturanTurnamen p) {
        return new Object[]{
                safe(p.getSingkatanGame()),
                safe(p.getNamaTurnamen()),
                p.formatPoinSummary(),
                p.formatBoSummary(),
                p.formatTopPlayoffSummary(),
                safe(p.getWsHost()) + ":" + p.getWsPort()
        };
    }

    public int getSelectedModelRowIndex() {
        int viewRow = table.getSelectedRow();
        return viewRow < 0 ? -1 : table.convertRowIndexToModel(viewRow);
    }

    public void fillForm(PengaturanTurnamen entry) {
        suppressFormEvents = true;
        try {
            UiFactory.selectById(cmbGame, entry.getIdGame());
            txtNamaTurnamen.setText(entry.getNamaTurnamen() != null ? entry.getNamaTurnamen() : "");
            PengaturanTurnamen.FormatTurnamen format = entry.resolveFormatTurnamen();
            PengaturanTurnamen.SistemEliminasi elim = entry.resolveSistemEliminasi();
            cmbFormatTurnamen.setSelectedItem(format);
            cmbSistemEliminasi.setSelectedItem(elim);
            spPoinMenang.setValue(clamp(entry.getPoinMenang(), 0, 10));
            spPoinSeri.setValue(clamp(entry.getPoinSeri(), 0, 10));
            spPoinKalah.setValue(clamp(entry.getPoinKalah(), 0, 10));
            spBoLiga.setValue(clamp(entry.getBoLiga(), 0, 9));
            spBoPlayoff.setValue(clamp(entry.getBoPlayoff(), 0, 9));
            spTopPlayoff.setValue(clamp(entry.getTopLolosPlayoff(), 0, 16));
            txtWsHost.setText(entry.getWsHost() != null ? entry.getWsHost() : "127.0.0.1");
            spWsPort.setValue(clamp(entry.getWsPort(), 1024, 65535));
            applyFormatFieldState();
            setEditMode(true);
            formDirty = false;
        } finally {
            suppressFormEvents = false;
        }
    }

    public void clearFormForCreate() {
        suppressFormEvents = true;
        try {
            table.clearSelection();
            if (cmbGame.getItemCount() > 0) {
                cmbGame.setSelectedIndex(0);
            }
            txtNamaTurnamen.setText("");
            CabangGame selected = getSelectedGame();
            PengaturanTurnamen.GamePreset preset = PengaturanTurnamen.presetForGame(
                    selected != null ? selected.getSingkatan() : null);
            applyPresetValues(preset);
            txtWsHost.setText("127.0.0.1");
            spWsPort.setValue(3000);
            setEditMode(false);
            formDirty = false;
            txtNamaTurnamen.requestFocusInWindow();
        } finally {
            suppressFormEvents = false;
        }
    }

    public void applyGamePreset(PengaturanTurnamen.GamePreset preset) {
        if (preset == null) {
            return;
        }
        suppressFormEvents = true;
        try {
            applyPresetValues(preset);
        } finally {
            suppressFormEvents = false;
        }
    }

    public void applyFormatFieldState() {
        PengaturanTurnamen.FormatTurnamen fmt = getSelectedFormatTurnamen();
        boolean hasLiga = fmt != PengaturanTurnamen.FormatTurnamen.KNOCKOUT_ONLY;
        boolean hasKnockout = fmt != PengaturanTurnamen.FormatTurnamen.LIGA_ONLY;
        boolean isHybrid = fmt == PengaturanTurnamen.FormatTurnamen.LIGA_KNOCKOUT;

        if (hasLiga) {
            if (getBoLigaInput() <= 0) {
                spBoLiga.setValue(fmt == PengaturanTurnamen.FormatTurnamen.LIGA_ONLY ? 1 : 3);
            }
            if (!hasKnockout && getPoinMenangInput() == 0 && getPoinSeriInput() == 0 && getPoinKalahInput() == 0) {
                spPoinMenang.setValue(1);
            } else if (isHybrid && getPoinMenangInput() == 0 && getPoinSeriInput() == 0 && getPoinKalahInput() == 0) {
                spPoinMenang.setValue(3);
                spPoinSeri.setValue(1);
            }
        } else {
            spPoinMenang.setValue(0);
            spPoinSeri.setValue(0);
            spPoinKalah.setValue(0);
            spBoLiga.setValue(0);
        }

        if (hasKnockout) {
            if (getBoPlayoffInput() <= 0) {
                spBoPlayoff.setValue(isHybrid ? 5 : 3);
            }
        } else {
            spBoPlayoff.setValue(0);
        }

        if (isHybrid) {
            if (getTopPlayoffInput() < 2) {
                spTopPlayoff.setValue(4);
            }
        } else {
            spTopPlayoff.setValue(0);
        }

        spPoinMenang.setEnabled(hasLiga);
        spPoinSeri.setEnabled(hasLiga);
        spPoinKalah.setEnabled(hasLiga);
        spBoLiga.setEnabled(hasLiga);
        spBoPlayoff.setEnabled(hasKnockout);
        spTopPlayoff.setEnabled(isHybrid);
        cmbSistemEliminasi.setEnabled(hasKnockout);
        lblFormatHint.setText(fmt.description());
    }

    private void applyPresetValues(PengaturanTurnamen.GamePreset preset) {
        cmbFormatTurnamen.setSelectedItem(preset.format());
        cmbSistemEliminasi.setSelectedItem(preset.eliminasi());
        spPoinMenang.setValue(clamp(preset.poinMenang(), 0, 10));
        spPoinSeri.setValue(clamp(preset.poinSeri(), 0, 10));
        spPoinKalah.setValue(clamp(preset.poinKalah(), 0, 10));
        spBoLiga.setValue(clamp(preset.boLiga(), 0, 9));
        spBoPlayoff.setValue(clamp(preset.boPlayoff(), 0, 9));
        spTopPlayoff.setValue(clamp(preset.topLolosPlayoff(), 0, 16));
        applyFormatFieldState();
    }

    public boolean confirmDelete(PengaturanTurnamen entry) {
        int choice = JOptionPane.showConfirmDialog(
                this,
                "Yakin menghapus pengaturan turnamen \"" + safe(entry.getNamaTurnamen())
                        + "\" (ID " + entry.getId() + ")?",
                "Konfirmasi Hapus",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE);
        return choice == JOptionPane.YES_OPTION;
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
        chooser.setDialogTitle("Simpan Laporan Pengaturan Turnamen (PDF)");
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

    // ===== Registrasi aksi, fokus, & getter nilai input untuk Controller =====

    public void onRefresh(Runnable action) {
        Objects.requireNonNull(action, "action");
        btnRefresh.addActionListener(e -> action.run());
    }

    public void onExportPdf(Runnable action) {
        Objects.requireNonNull(action, "action");
        btnExportPdf.addActionListener(e -> action.run());
    }

    public void onSave(Runnable action) {
        Objects.requireNonNull(action, "action");
        btnSimpan.addActionListener(e -> action.run());
    }

    public void onReset(Runnable action) {
        Objects.requireNonNull(action, "action");
        btnReset.addActionListener(e -> action.run());
    }

    public void onDelete(Runnable action) {
        Objects.requireNonNull(action, "action");
        btnHapus.addActionListener(e -> action.run());
    }

    public void onRowSelected(Runnable action) {
        Objects.requireNonNull(action, "action");
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && !suppressSelectionSync) {
                action.run();
            }
        });
    }

    public void onGameChanged(Runnable action) {
        Objects.requireNonNull(action, "action");
        cmbGame.addActionListener(e -> {
            if (!suppressFormEvents) {
                action.run();
            }
        });
    }

    public void onFormatTurnamenChanged(Runnable action) {
        Objects.requireNonNull(action, "action");
        cmbFormatTurnamen.addActionListener(e -> {
            if (!suppressFormEvents) {
                action.run();
            }
        });
    }

    public boolean isEditMode() {
        return editMode;
    }

    public PengaturanTurnamen.FormatTurnamen getSelectedFormatTurnamen() {
        PengaturanTurnamen.FormatTurnamen selected =
                (PengaturanTurnamen.FormatTurnamen) cmbFormatTurnamen.getSelectedItem();
        return selected != null ? selected : PengaturanTurnamen.FormatTurnamen.LIGA_KNOCKOUT;
    }

    public PengaturanTurnamen.SistemEliminasi getSelectedSistemEliminasi() {
        PengaturanTurnamen.SistemEliminasi selected =
                (PengaturanTurnamen.SistemEliminasi) cmbSistemEliminasi.getSelectedItem();
        return selected != null ? selected : PengaturanTurnamen.SistemEliminasi.DOUBLE;
    }

    public void focusGameSelector() {
        cmbGame.requestFocusInWindow();
    }

    public void focusNamaTurnamen() {
        txtNamaTurnamen.requestFocusInWindow();
    }

    public void focusWsHost() {
        txtWsHost.requestFocusInWindow();
    }

    public CabangGame getSelectedGame() {
        int idx = cmbGame.getSelectedIndex();
        return idx >= 0 ? cmbGame.getItemAt(idx) : null;
    }

    public String getNamaTurnamenInput() {
        return txtNamaTurnamen.getText();
    }

    public String getWsHostInput() {
        return txtWsHost.getText();
    }

    public int getPoinMenangInput() {
        return (Integer) spPoinMenang.getValue();
    }

    public int getPoinSeriInput() {
        return (Integer) spPoinSeri.getValue();
    }

    public int getPoinKalahInput() {
        return (Integer) spPoinKalah.getValue();
    }

    public int getBoLigaInput() {
        return (Integer) spBoLiga.getValue();
    }

    public int getBoPlayoffInput() {
        return (Integer) spBoPlayoff.getValue();
    }

    public int getTopPlayoffInput() {
        return (Integer) spTopPlayoff.getValue();
    }

    public int getWsPortInput() {
        return (Integer) spWsPort.getValue();
    }

    // ===== Helper Komponen Esports Arena Dark =====

    private static JPanel createArenaCard(LayoutManager layout) {
        JPanel card = new JPanel(layout);
        card.setBackground(CARD_BG);
        card.putClientProperty(FlatClientProperties.STYLE, CARD_STYLE);
        return card;
    }

    private static JButton createGoldButton(String text, String tooltip) {
        return createStyledButton(text, GOLD_BTN_STYLE, tooltip);
    }

    private static JButton createSecondaryButton(String text, String tooltip) {
        return createStyledButton(text, SECONDARY_BTN_STYLE, tooltip);
    }

    private static JButton createDangerButton(String text, String tooltip) {
        return createStyledButton(text, DANGER_BTN_STYLE, tooltip);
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

    private static <T> JComboBox<T> createArenaComboBox() {
        JComboBox<T> combo = new JComboBox<>();
        styleArenaComboBox(combo);
        return combo;
    }

    private static <T> JComboBox<T> createArenaComboBox(T[] items) {
        JComboBox<T> combo = new JComboBox<>(items);
        styleArenaComboBox(combo);
        return combo;
    }

    private static <T> void styleArenaComboBox(JComboBox<T> combo) {
        combo.setBackground(INPUT_BG);
        combo.setForeground(INPUT_FG);
        combo.putClientProperty(FlatClientProperties.STYLE, COMBO_STYLE);
        combo.setRenderer(new ArenaComboRenderer());
    }

    private static JSpinner createArenaSpinner(SpinnerNumberModel model) {
        JSpinner spinner = new JSpinner(model);
        styleArenaSpinner(spinner);
        return spinner;
    }

    private static void styleArenaSpinner(JSpinner spinner) {
        spinner.setBackground(INPUT_BG);
        spinner.setForeground(INPUT_FG);
        spinner.putClientProperty(FlatClientProperties.STYLE, SPINNER_STYLE);
        if (spinner.getEditor() instanceof JSpinner.DefaultEditor editor) {
            JFormattedTextField tf = editor.getTextField();
            tf.setBackground(INPUT_BG);
            tf.setForeground(INPUT_FG);
            tf.setCaretColor(ACCENT_GOLD);
        }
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

    // ===== Komponen Kustom Hero Banner & Emblem Geometris =====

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

    /** Emblem pengaturan geometris minimalis tanpa elemen kartun. */
    private static final class ArenaConfigEmblem extends JComponent {
        private static final long serialVersionUID = 1L;

        private ArenaConfigEmblem() {
            Dimension size = new Dimension(36, 36);
            setPreferredSize(size);
            setMinimumSize(size);
            setMaximumSize(size);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                RoundRectangle2D box = new RoundRectangle2D.Double(0.5, 0.5, 35, 35, 10, 10);
                g2.setColor(new Color(15, 23, 42, 110));
                g2.fill(box);
                g2.setColor(new Color(250, 204, 21, 140));
                g2.draw(box);

                // Tiga slider kontrol geometris bersih
                g2.setColor(ACCENT_GOLD);
                g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.drawLine(10, 12, 26, 12);
                g2.drawLine(10, 18, 26, 18);
                g2.drawLine(10, 24, 26, 24);
                g2.fillOval(19, 9, 5, 5);
                g2.fillOval(12, 15, 5, 5);
                g2.fillOval(20, 21, 5, 5);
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

    // ===== Styling Tabel Esports Arena Dark =====

    private JTable configureTable(JTable table) {
        table.setAutoCreateRowSorter(true);
        table.setFillsViewportHeight(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(36);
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
        header.setPreferredSize(new Dimension(header.getPreferredSize().width, 36));
        header.setDefaultRenderer(new PengaturanHeaderRenderer());

        PengaturanCellRenderer cellRenderer = new PengaturanCellRenderer();
        GameBadgeRenderer gameBadgeRenderer = new GameBadgeRenderer();
        PillCellRenderer playoffBadgeRenderer = new PillCellRenderer(BADGE_PLAYOFF_BG, BADGE_PLAYOFF_FG, BADGE_PLAYOFF_BORDER);

        TableColumnModel cols = table.getColumnModel();
        for (int i = 0; i < cols.getColumnCount(); i++) {
            if (i == 0) {
                cols.getColumn(i).setCellRenderer(gameBadgeRenderer);
            } else if (i == 4) {
                cols.getColumn(i).setCellRenderer(playoffBadgeRenderer);
            } else {
                cols.getColumn(i).setCellRenderer(cellRenderer);
            }
        }

        cols.getColumn(0).setMinWidth(76);
        cols.getColumn(0).setPreferredWidth(84);
        cols.getColumn(0).setMaxWidth(104);

        cols.getColumn(1).setMinWidth(200);
        cols.getColumn(1).setPreferredWidth(275);

        cols.getColumn(2).setMinWidth(95);
        cols.getColumn(2).setPreferredWidth(105);
        cols.getColumn(2).setMaxWidth(125);

        cols.getColumn(3).setMinWidth(160);
        cols.getColumn(3).setPreferredWidth(185);
        cols.getColumn(3).setMaxWidth(225);

        cols.getColumn(4).setMinWidth(90);
        cols.getColumn(4).setPreferredWidth(100);
        cols.getColumn(4).setMaxWidth(120);

        cols.getColumn(5).setMinWidth(125);
        cols.getColumn(5).setPreferredWidth(145);
        cols.getColumn(5).setMaxWidth(175);

        table.addMouseMotionListener(new MouseMotionAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                int row = table.rowAtPoint(e.getPoint());
                if (row != hoveredRow) {
                    hoveredRow = row;
                    table.repaint();
                }
            }
        });
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseExited(MouseEvent e) {
                if (hoveredRow != -1) {
                    hoveredRow = -1;
                    table.repaint();
                }
            }
        });
        return table;
    }

    private static void installResponsiveTableResize(JScrollPane scroll, JTable target) {
        TableColumnModel cols = target.getColumnModel();
        int sum = 0;
        for (int i = 0; i < cols.getColumnCount(); i++) {
            sum += Math.max(cols.getColumn(i).getMinWidth(), 60);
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

    private Color rowBackground(boolean isSelected, int viewRow) {
        if (isSelected) {
            return TABLE_SELECTED_BG;
        }
        if (viewRow == hoveredRow || viewRow % 2 == 1) {
            return TABLE_ROW_ALT_BG;
        }
        return CARD_BG;
    }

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

    private static final class PengaturanHeaderRenderer extends DefaultTableCellRenderer {
        private static final long serialVersionUID = 1L;

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            String headerText = value != null ? String.valueOf(value).toUpperCase(Locale.ROOT) : "";
            super.getTableCellRendererComponent(table, headerText, false, false, row, column);
            setBackground(TABLE_HEADER_BG);
            setForeground(TABLE_HEADER_FG);
            setFont(getFont().deriveFont(Font.BOLD, 11f));
            setHorizontalAlignment(column == 1 ? SwingConstants.LEFT : SwingConstants.CENTER);
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, CARD_BORDER),
                    BorderFactory.createEmptyBorder(0, 10, 0, 10)
            ));
            setOpaque(true);
            return this;
        }
    }

    private final class PengaturanCellRenderer extends DefaultTableCellRenderer {
        private static final long serialVersionUID = 1L;

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            super.getTableCellRendererComponent(table, value, isSelected, false, row, column);
            setBackground(rowBackground(isSelected, row));
            setHorizontalAlignment(column == 1 ? SwingConstants.LEFT : SwingConstants.CENTER);
            setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
            if (column == 1) {
                setForeground(isSelected ? Color.WHITE : TEXT_PRIMARY);
                setFont(table.getFont().deriveFont(Font.BOLD, 13f));
            } else if (column == 5) {
                setForeground(TEXT_MUTED);
                setFont(table.getFont().deriveFont(Font.PLAIN, 12.5f));
            } else {
                setForeground(isSelected ? Color.WHITE : TEXT_BODY);
                setFont(table.getFont().deriveFont(Font.PLAIN, 13f));
            }
            setOpaque(true);
            return this;
        }
    }

    private final class GameBadgeRenderer extends DefaultTableCellRenderer {
        private static final long serialVersionUID = 1L;
        private String gameCode = "-";

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            super.getTableCellRendererComponent(table, "", isSelected, false, row, column);
            setBackground(rowBackground(isSelected, row));
            setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
            gameCode = value != null ? String.valueOf(value).trim().toUpperCase(Locale.ROOT) : "-";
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

                BadgePalette palette = GAME_BADGE_PALETTES.getOrDefault(gameCode, BADGE_DEFAULT_GAME);
                Font font = getFont().deriveFont(Font.BOLD, 10.5f);
                FontMetrics fm = g2.getFontMetrics(font);
                int pillW = fm.stringWidth(gameCode) + 18;
                int pillH = 22;
                int startX = Math.max(6, (getWidth() - pillW) / 2);
                int pillY = (getHeight() - pillH) / 2;

                g2.setColor(palette.background());
                g2.fillRoundRect(startX, pillY, pillW, pillH, 10, 10);
                g2.setColor(palette.border());
                g2.setStroke(new BasicStroke(1f));
                g2.drawRoundRect(startX, pillY, pillW - 1, pillH - 1, 10, 10);
                g2.setFont(font);
                g2.setColor(palette.foreground());
                int textY = pillY + ((pillH - fm.getHeight()) / 2) + fm.getAscent();
                g2.drawString(gameCode, startX + 9, textY);
            } finally {
                g2.dispose();
            }
        }
    }

    private final class PillCellRenderer extends DefaultTableCellRenderer {
        private static final long serialVersionUID = 1L;
        private final Color pillBg;
        private final Color pillFg;
        private final Color pillBorder;
        private String pillText = "-";

        private PillCellRenderer(Color pillBg, Color pillFg, Color pillBorder) {
            this.pillBg = pillBg;
            this.pillFg = pillFg;
            this.pillBorder = pillBorder;
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            super.getTableCellRendererComponent(table, "", isSelected, false, row, column);
            setBackground(rowBackground(isSelected, row));
            setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
            pillText = value != null ? String.valueOf(value) : "-";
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

                if ("-".equals(pillText)) {
                    Font mutedFont = getFont().deriveFont(Font.PLAIN, 13f);
                    FontMetrics fm = g2.getFontMetrics(mutedFont);
                    g2.setFont(mutedFont);
                    g2.setColor(TEXT_MUTED);
                    int tx = (getWidth() - fm.stringWidth("-")) / 2;
                    int ty = ((getHeight() - fm.getHeight()) / 2) + fm.getAscent();
                    g2.drawString("-", tx, ty);
                    return;
                }

                Font font = getFont().deriveFont(Font.BOLD, 10.5f);
                FontMetrics fm = g2.getFontMetrics(font);
                int pillW = fm.stringWidth(pillText) + 18;
                int pillH = 22;
                int startX = Math.max(6, (getWidth() - pillW) / 2);
                int pillY = (getHeight() - pillH) / 2;

                g2.setColor(pillBg);
                g2.fillRoundRect(startX, pillY, pillW, pillH, 10, 10);
                g2.setColor(pillBorder);
                g2.setStroke(new BasicStroke(1f));
                g2.drawRoundRect(startX, pillY, pillW - 1, pillH - 1, 10, 10);
                g2.setFont(font);
                g2.setColor(pillFg);
                int textY = pillY + ((pillH - fm.getHeight()) / 2) + fm.getAscent();
                g2.drawString(pillText, startX + 9, textY);
            } finally {
                g2.dispose();
            }
        }
    }

    private record BadgePalette(Color background, Color foreground, Color border) {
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

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private static String safe(String text) {
        return text != null && !text.isBlank() ? text : "-";
    }
}
