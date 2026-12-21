package com.sipeka.client.view;

import com.formdev.flatlaf.FlatClientProperties;
import com.sipeka.client.controller.ReportController;
import com.sipeka.client.util.Session;
import com.sipeka.client.util.UiTheme;
import com.sipeka.client.view.component.PillLabel;
import net.miginfocom.swing.MigLayout;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableModel;
import javax.swing.table.TableCellRenderer;
import java.awt.*;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

import static com.sipeka.client.view.UiKit.*;

/**
 * Modul 6 — View Report / Laporan (PIC: Azka).
 * <p>
 * Pure View (MVC): hanya membangun komponen Swing untuk 2 tab
 * (Laporan Arus Kas &amp; Laporan Kompetisi).
 * Seluruh pemanggilan API, SwingWorker, validasi filter, dan event listener
 * dikelola oleh {@link ReportController}.
 */
public class ReportPanel extends JPanel {
    private static final long serialVersionUID = 1L;

    public static final String T_MLBB = "Polindra Esports League S1 (MLBB)";
    public static final String T_VALORANT = "Polindra Valorant Cup 2026";
    public static final int SLOT_PLAYOFFS = 4;

    // ===== Dark theme palette (selaras dengan UserManagementPanel.styleFormTree) =====
    private static final Color DARK_BG = new Color(0x0B0A14);
    private static final Color DARK_CARD = new Color(0x131120);
    private static final Color DARK_SURFACE = new Color(0x1A172B);
    private static final Color DARK_BORDER = new Color(0x26213E);
    private static final Color DARK_TEXT = new Color(0xF8FAFC);
    private static final Color DARK_MUTED = new Color(0x94A3B8);
    private static final Color DARK_SUBTLE = new Color(0xCBD5E1);
    private static final Color INDIGO_ACCENT = new Color(0x7C3AED);

    // FlatLaf style strings (sama persis dengan UserManagementPanel.styleFormTree)
    private static final String INPUT_STYLE =
            "arc: 12; background: #1A172B; foreground: #F8FAFC; "
                    + "borderColor: #26213E; focusedBorderColor: #7C3AED";
    private static final String COMBO_STYLE =
            "arc: 12; background: #1A172B; foreground: #F8FAFC; "
                    + "borderColor: #26213E; focusedBorderColor: #7C3AED; "
                    + "buttonBackground: #1A172B; buttonEditableBackground: #1A172B; "
                    + "buttonArrowColor: #94A3B8; buttonSeparatorColor: #26213E";
    private static final String SECONDARY_BTN_STYLE =
            "arc: 12; background: #1A172B; foreground: #F8FAFC; "
                    + "hoverBackground: #26213E; pressedBackground: #131120; "
                    + "borderColor: #26213E; borderWidth: 1; focusWidth: 0; font: bold; margin: 6,14,6,14";
    private static final String PRIMARY_BTN_STYLE =
            "arc: 12; background: #7C3AED; foreground: #F8FAFC; "
                    + "hoverBackground: #6D28D9; pressedBackground: #5B21B6; "
                    + "borderWidth: 0; focusWidth: 0; font: bold; margin: 6,14,6,14";
    private static final String DANGER_BTN_STYLE =
            "arc: 12; background: #EF4444; foreground: #F8FAFC; "
                    + "hoverBackground: #DC2626; pressedBackground: #B91C1C; "
                    + "borderWidth: 0; focusWidth: 0; font: bold; margin: 6,14,6,14";
    private static final String SUCCESS_BTN_STYLE =
            "arc: 12; background: #10B981; foreground: #0B0A14; "
                    + "hoverBackground: #059669; pressedBackground: #047857; "
                    + "borderWidth: 0; focusWidth: 0; font: bold; margin: 6,14,6,14";
    private static final String CARD_STYLE =
            "arc: 12; background: #131120; border: 1,1,1,1,#26213E,1,12";
    private static final String WRAP_STYLE = "background: #0B0A14";

    private static final Color CYAN_BADGE_BG = new Color(34, 211, 238, 70);
    private static final Color CYAN_BADGE_BORDER = new Color(34, 211, 238, 120);

    // ===== KPI Labels =====
    private final JLabel lblMasuk = statValue();
    private final JLabel lblAdmin = statValue();
    private final JLabel lblKeluar = statValue();
    private final JLabel lblBersih = statValue();

    private final JLabel lblJmlTim = statValue();
    private final JLabel lblJmlMatch = statValue();
    private final JLabel lblJmlGame = statValue();
    private final JLabel lblPemuncak = statValue();

    // ===== Komponen Tab 1: Laporan Arus Kas =====
    private DefaultTableModel arusKasModel;
    private JTable arusKasTable;
    private JTable klasemenTable;
    private final JTextField txtArusAwal = field("2026-11-01", "yyyy-MM-dd");
    private final JTextField txtArusAkhir = field("2026-12-31", "yyyy-MM-dd");
    private final JComboBox<String> cbArusJenis = new JComboBox<>(new String[]{"Semua", "MASUK", "KELUAR"});
    private final JComboBox<String> cbArusKategori = new JComboBox<>(new String[]{"Semua Kategori"});
    private final JButton btnTerapkanFilter = button("Terapkan Filter", BLUE);
    private final JButton btnResetFilter = button("Reset", null);
    private final JButton btnExportArusPdf = button("Ekspor PDF", RED);

    // ===== Komponen Tab 2: Laporan Kompetisi =====
    private final DefaultTableModel klasemenModel = model(
            new String[]{"Peringkat", "Nama Tim", "Singkatan", "Main", "Menang", "Kalah",
                    "Game Menang", "Game Kalah", "Selisih Game", "Poin", "Status Fase"},
            new Class<?>[]{Integer.class, String.class, String.class, Integer.class, Integer.class, Integer.class,
                    Integer.class, Integer.class, Integer.class, Integer.class, String.class});
    private final JComboBox<String> cbTurnamen = new JComboBox<>(new String[]{T_MLBB, T_VALORANT});
    private final JButton btnExportKompetisiPdf = button("Ekspor PDF", BLUE);

    private final transient ReportController controller;

    public ReportPanel() {
        initializeUI();
        this.controller = new ReportController(this);
    }

    private void initializeUI() {
        setLayout(new MigLayout("fill, insets 16 24 22 24", "[0::, grow, fill]", "[0::, grow, fill]"));
        setBackground(DARK_BG);
        setOpaque(true);

        JTabbedPane tabs = createDarkTabs();
        if (Session.hasAksesKas()) {
            tabs.addTab("Laporan Arus Kas", createArusKasTab());
        }
        tabs.addTab("Laporan Kompetisi", createKompetisiTab());
        add(tabs, "grow");

        applyDarkStatLabel(lblMasuk);
        applyDarkStatLabel(lblAdmin);
        applyDarkStatLabel(lblKeluar);
        applyDarkStatLabel(lblBersih);
        applyDarkStatLabel(lblJmlTim);
        applyDarkStatLabel(lblJmlMatch);
        applyDarkStatLabel(lblJmlGame);
        applyDarkStatLabel(lblPemuncak);
    }

    // ===== Custom JTabbedPane: dark underline tabs (FlatLaf client property) =====
    private JTabbedPane createDarkTabs() {
        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(new Font("Segoe UI", Font.BOLD, 13));
        tabs.setOpaque(true);
        tabs.setBackground(DARK_BG);
        tabs.putClientProperty(FlatClientProperties.TABBED_PANE_TAB_TYPE,
                FlatClientProperties.TABBED_PANE_TAB_TYPE_UNDERLINED);
        tabs.putClientProperty(FlatClientProperties.STYLE,
                "tabHeight: 40; tabSelectionHeight: 3; background: #0B0A14; foreground: #94A3B8; "
                        + "selectedBackground: #131120; selectedForeground: #F8FAFC; "
                        + "underlineColor: #7C3AED; inactiveUnderlineColor: #26213E; hoverColor: #1A172B");
        return tabs;
    }

    // ===== Styling helpers (FlatLaf client properties only, no custom UI delegates) =====

    private void styleDarkInput(JTextField tf) {
        tf.putClientProperty(FlatClientProperties.STYLE, INPUT_STYLE);
        tf.setForeground(DARK_TEXT);
        tf.setBackground(DARK_SURFACE);
    }

    private void styleDarkComboBox(JComboBox<?> cb) {
        cb.putClientProperty(FlatClientProperties.STYLE, COMBO_STYLE);
        cb.setForeground(DARK_TEXT);
        cb.setBackground(DARK_SURFACE);
    }

    private void styleDarkSecondaryButton(JButton b) {
        b.putClientProperty(FlatClientProperties.STYLE, SECONDARY_BTN_STYLE);
    }

    private void styleDarkPrimaryButton(JButton b) {
        b.putClientProperty(FlatClientProperties.STYLE, PRIMARY_BTN_STYLE);
    }

    private void styleDarkDangerButton(JButton b) {
        b.putClientProperty(FlatClientProperties.STYLE, DANGER_BTN_STYLE);
    }

    private void styleDarkSuccessButton(JButton b) {
        b.putClientProperty(FlatClientProperties.STYLE, SUCCESS_BTN_STYLE);
    }

    private void applyDarkStatLabel(JLabel l) {
        l.setForeground(DARK_TEXT);
    }

    private void styleDarkCard(JPanel card) {
        card.setBackground(DARK_CARD);
        card.putClientProperty(FlatClientProperties.STYLE, CARD_STYLE);
    }

    private void styleDarkWrap(JPanel wrap) {
        wrap.setBackground(DARK_BG);
        wrap.setOpaque(true);
    }

    private void styleDarkTable(JTable table) {
        table.setBackground(DARK_CARD);
        table.setForeground(DARK_TEXT);
        table.setGridColor(DARK_BORDER);
        table.setSelectionBackground(INDIGO_ACCENT);
        table.setSelectionForeground(DARK_TEXT);
        table.setRowHeight(36);
        table.setShowHorizontalLines(true);
        table.setShowVerticalLines(false);
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setFillsViewportHeight(true);
        table.setOpaque(false);

        var header = table.getTableHeader();
        header.setBackground(DARK_SURFACE);
        header.setForeground(DARK_SUBTLE);
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, DARK_BORDER));
        header.setFont(new Font("Segoe UI", Font.BOLD, 12));
        header.setReorderingAllowed(false);
        header.setOpaque(false);

        DefaultTableCellRenderer headerRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                           boolean hasFocus, int row, int column) {
                super.getTableCellRendererComponent(table, value, false, false, row, column);
                setBackground(DARK_SURFACE);
                setForeground(DARK_SUBTLE);
                setFont(new Font("Segoe UI", Font.BOLD, 12));
                setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 0, 1, 0, DARK_BORDER),
                        BorderFactory.createEmptyBorder(0, 14, 0, 14)));
                return this;
            }
        };
        header.setDefaultRenderer(headerRenderer);

        DefaultTableCellRenderer darkCellRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                           boolean hasFocus, int row, int column) {
                super.getTableCellRendererComponent(table, value, isSelected, false, row, column);
                setBorder(BorderFactory.createEmptyBorder(0, 14, 0, 14));
                setForeground(DARK_TEXT);
                setBackground(isSelected ? INDIGO_ACCENT : (row % 2 == 0 ? DARK_CARD : DARK_SURFACE));
                return this;
            }
        };
        table.setDefaultRenderer(Object.class, darkCellRenderer);
        table.setDefaultRenderer(Number.class, darkCellRenderer);
        table.setDefaultRenderer(Integer.class, darkCellRenderer);
        table.setDefaultRenderer(String.class, darkCellRenderer);
    }

    private static TableCellRenderer darkCenterRenderer() {
        return new DefaultTableCellRenderer() {
            { setHorizontalAlignment(SwingConstants.CENTER); }

            @Override
            public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean foc, int r, int c) {
                super.getTableCellRendererComponent(t, v == null ? "" : String.valueOf(v), sel, foc, r, c);
                setForeground(DARK_TEXT);
                return this;
            }
        };
    }

    private static TableCellRenderer darkTextRenderer(Function<Object, String> fmt, int align, Function<Object, Color> fg) {
        return new DefaultTableCellRenderer() {
            { setHorizontalAlignment(align); }

            @Override
            public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean foc, int r, int c) {
                super.getTableCellRendererComponent(t, v == null ? "" : fmt.apply(v), sel, foc, r, c);
                setForeground(fg != null && v != null ? fg.apply(v) : DARK_TEXT);
                return this;
            }
        };
    }

    private static TableCellRenderer darkRupiahRenderer(boolean colorize) {
        return new DefaultTableCellRenderer() {
            { setHorizontalAlignment(SwingConstants.RIGHT); }

            @Override
            public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean foc, int r, int c) {
                super.getTableCellRendererComponent(t, v instanceof Number n ? rupiah(n.longValue()) : String.valueOf(v),
                        sel, foc, r, c);
                setForeground(colorize && v instanceof Number n && n.longValue() < 0 ? RED : DARK_TEXT);
                return this;
            }
        };
    }

    private static TableCellRenderer darkBadgeRenderer() {
        return new DefaultTableCellRenderer() {
            private Color badge = TEXT_MUTED;

            { setHorizontalAlignment(CENTER); }

            @Override
            public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean foc, int r, int c) {
                super.getTableCellRendererComponent(t, v, sel, foc, r, c);
                badge = STATUS_COLORS.getOrDefault(String.valueOf(v), TEXT_MUTED);
                setFont(t.getFont().deriveFont(Font.BOLD, 11f));
                setForeground(badge);
                return this;
            }

            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getBackground());
                g2.fillRect(0, 0, getWidth(), getHeight());
                FontMetrics fm = g2.getFontMetrics(getFont());
                int w = fm.stringWidth(getText()) + 20;
                int h = fm.getHeight() + 6;
                int x = (getWidth() - w) / 2;
                int y = (getHeight() - h) / 2;
                g2.setColor(new Color(badge.getRed(), badge.getGreen(), badge.getBlue(), 70));
                g2.fillRoundRect(x, y, w, h, h, h);
                g2.dispose();
                getUI().paint(g, this);
            }
        };
    }

    private void styleDarkTableCard(JPanel card) {
        styleDarkCard(card);
        for (Component comp : card.getComponents()) {
            if (comp instanceof JPanel head) {
                for (Component hc : head.getComponents()) {
                    if (hc instanceof JPanel titles) {
                        for (Component tc : titles.getComponents()) {
                            if (tc instanceof JLabel l) {
                                l.setForeground(l.getFont().getSize() >= 14 ? DARK_TEXT : DARK_MUTED);
                            }
                        }
                    } else if (hc instanceof JTextField tf) {
                        styleDarkInput(tf);
                    }
                }
            } else if (comp instanceof JScrollPane sp) {
                sp.setBorder(BorderFactory.createLineBorder(DARK_BORDER));
                sp.getViewport().setBackground(DARK_CARD);
                sp.setBackground(DARK_CARD);
                sp.getViewport().setOpaque(false);
            } else if (comp instanceof JLabel l) {
                l.setForeground(DARK_MUTED);
            }
        }
    }

    // ===== KPI card (mirip UserManagementPanel statCard tapi dark) =====
    private JPanel createDarkKpiCard(String title, JLabel value, String sub, Color accentColor) {
        JPanel card = new JPanel(new MigLayout("fillx, wrap 1, insets 14 16 14 16, gapy 6", "[0::, grow, fill]"));
        card.setBackground(DARK_CARD);
        card.putClientProperty(FlatClientProperties.STYLE, CARD_STYLE);

        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 11));
        titleLabel.setForeground(DARK_MUTED);

        JLabel subLabel = new JLabel(sub);
        subLabel.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        subLabel.setForeground(DARK_MUTED);

        applyDarkStatLabel(value);
        value.setFont(new Font("Segoe UI", Font.BOLD, 20));

        card.add(titleLabel);
        card.add(value);
        card.add(subLabel);
        return card;
    }

    // ===== Tab builders =====

    private JPanel createArusKasTab() {
        JPanel wrap = tabWrapper("[][][180::, grow, fill]");
        styleDarkWrap(wrap);

        arusKasModel = model(
                new String[]{"Tanggal & Waktu", "No. Transaksi", "Kategori", "Jenis", "Metode",
                        "Kas Masuk", "Biaya Admin", "Kas Keluar", "Nominal Bersih", "Saldo Berjalan"},
                new Class<?>[]{String.class, String.class, String.class, String.class, String.class,
                        Long.class, Long.class, Long.class, Long.class, Long.class});

        arusKasTable = table(arusKasModel);
        styleDarkTable(arusKasTable);
        render(arusKasTable, darkCenterRenderer(), 0);
        render(arusKasTable, darkBadgeRenderer(), 3);
        render(arusKasTable, darkRupiahRenderer(false), 5, 6, 7);
        render(arusKasTable, darkRupiahRenderer(true), 8, 9);
        widths(arusKasTable, 145, 165, 160, 105, 140, 130, 120, 130, 140, 145);

        JPanel filter = card("fillx, insets 18 22 18 22, gapx 16, gapy 12",
                "[0:135:, grow, fill][0:135:, grow, fill][0:130:, grow, fill][0:190:, grow 130, fill][pref!]",
                "[bottom]");
        styleDarkCard(filter);
        filter.add(filterField("Periode Awal", txtArusAwal));
        filter.add(filterField("Periode Akhir", txtArusAkhir));
        filter.add(filterField("Jenis Transaksi", cbArusJenis));
        filter.add(filterField("Kategori Kas", cbArusKategori));

        JPanel filterActions = transparent("insets 0, gapx 10", "[pref!][pref!]", "[center]");
        filterActions.add(btnTerapkanFilter, "h 38!");
        filterActions.add(btnResetFilter, "h 38!");
        filter.add(filterActions, "aligny bottom");

        styleDarkInput(txtArusAwal);
        styleDarkInput(txtArusAkhir);
        styleDarkComboBox(cbArusJenis);
        styleDarkComboBox(cbArusKategori);
        styleDarkSecondaryButton(btnResetFilter);
        styleDarkPrimaryButton(btnTerapkanFilter);

        JPanel summary = transparent("fillx, insets 0, gapx 16",
                "[0:100:, grow, fill][0:100:, grow, fill][0:100:, grow, fill][0:100:, grow, fill]", "[]");
        summary.add(createDarkKpiCard("Total Kas Masuk (Kotor)", lblMasuk, "Sesuai filter periode", GREEN));
        summary.add(createDarkKpiCard("Total Biaya Admin", lblAdmin, "Potongan metode pembayaran", AMBER));
        summary.add(createDarkKpiCard("Total Kas Keluar", lblKeluar, "Operasional & hadiah", RED));
        summary.add(createDarkKpiCard("Arus Kas Bersih", lblBersih, "Masuk − Admin − Keluar", BLUE));

        wrap.add(filter, "growx, wrap");
        wrap.add(summary, "growx, wrap");
        JPanel tableCardPanel = tableCard("Rekapitulasi Arus Kas Panitia",
                "Khusus Bendahara & Admin  •  Saldo berjalan dihitung kronologis dari seluruh transaksi",
                arusKasTable, btnExportArusPdf);
        styleDarkTableCard(tableCardPanel);
        wrap.add(tableCardPanel, "grow");
        return wrap;
    }

    private JPanel createKompetisiTab() {
        JPanel wrap = tabWrapper("[][][180::, grow, fill]");
        styleDarkWrap(wrap);

        JPanel filter = card("fillx, insets 18 22 18 22, gapx 20, gapy 10",
                "[0:320:420, grow 60, fill][0::, grow 40]",
                "[bottom]");
        styleDarkCard(filter);
        filter.add(filterField("Turnamen Kompetisi", cbTurnamen));

        PillLabel formatBadge = new PillLabel("", SwingConstants.CENTER, 8, 16);
        formatBadge.configure(
                "Format: Liga & Playoffs  •  Top " + SLOT_PLAYOFFS + " Lolos Playoffs",
                UiTheme.CYAN,
                CYAN_BADGE_BG,
                CYAN_BADGE_BORDER);
        filter.add(formatBadge, "alignx right, aligny bottom, wmin 0");

        styleDarkComboBox(cbTurnamen);

        JPanel stats = transparent("fillx, insets 0, gapx 16",
                "[0:100:, grow, fill][0:100:, grow, fill][0:100:, grow, fill][0:100:, grow, fill]", "[]");
        stats.add(createDarkKpiCard("Jumlah Tim", lblJmlTim, "Tim pada klasemen", BLUE));
        stats.add(createDarkKpiCard("Total Pertandingan", lblJmlMatch, "Match tercatat", PURPLE));
        stats.add(createDarkKpiCard("Total Game Dimainkan", lblJmlGame, "Akumulasi game", AMBER));
        stats.add(createDarkKpiCard("Pemuncak Klasemen", lblPemuncak, "Unggulan #1 Playoffs", GREEN));

        klasemenTable = table(klasemenModel);
        styleDarkTable(klasemenTable);
        render(klasemenTable, darkCenterRenderer(), 0, 2, 3, 4, 5, 6, 7);
        render(klasemenTable, darkTextRenderer(
                v -> (Integer) v > 0 ? "+" + v : String.valueOf(v),
                SwingConstants.CENTER,
                v -> (Integer) v > 0 ? GREEN : (Integer) v < 0 ? RED : DARK_TEXT), 8);
        render(klasemenTable, boldDarkCenterRenderer(), 9);
        render(klasemenTable, darkBadgeRenderer(), 10);
        widths(klasemenTable, 95, 195, 100, 72, 85, 78, 120, 110, 120, 75, 165);

        lblPemuncak.setFont(lblPemuncak.getFont().deriveFont(16f));

        wrap.add(filter, "growx, wrap");
        wrap.add(stats, "growx, wrap");
        JPanel tableCardPanel = tableCard("Klasemen Akhir Regular Season",
                "Urutan: Poin → Selisih Game → Game Menang  •  Status kelolosan fase Playoffs",
                klasemenTable, btnExportKompetisiPdf);
        styleDarkTableCard(tableCardPanel);
        wrap.add(tableCardPanel, "grow");
        return wrap;
    }

    private static JPanel filterField(String caption, JComponent input) {
        JPanel box = transparent("wrap 1, fillx, insets 0, gapy 6", "[0::, grow, fill]", "[][]");
        box.add(label(caption, Font.BOLD, 12, DARK_MUTED), "wmin 0, growx");
        box.add(input, "h 38!, wmin 60, growx");
        return box;
    }

    private static javax.swing.table.TableCellRenderer boldDarkCenterRenderer() {
        javax.swing.table.TableCellRenderer base = darkCenterRenderer();
        return (t, v, sel, foc, r, c) -> {
            Component comp = base.getTableCellRendererComponent(t, v, sel, foc, r, c);
            comp.setFont(t.getFont().deriveFont(Font.BOLD));
            return comp;
        };
    }

    // ===== Delegasi reload untuk pemanggil luar (MainFrame / Realtime) =====

    public void reload() {
        controller.reload();
    }

    public ReportController getController() {
        return controller;
    }

    public boolean hasArusKasTab() {
        return arusKasModel != null && arusKasTable != null;
    }

    // ===== Pembaruan tampilan (dipanggil oleh ReportController di EDT) =====

    public void setArusKasRows(List<Object[]> rows) {
        if (arusKasModel == null) {
            return;
        }
        arusKasModel.setRowCount(0);
        for (Object[] r : rows) {
            arusKasModel.addRow(r);
        }
    }

    public void updateKategoriFilter(Set<String> kategoriSet) {
        Object prev = cbArusKategori.getSelectedItem();
        cbArusKategori.removeAllItems();
        cbArusKategori.addItem("Semua Kategori");
        kategoriSet.forEach(cbArusKategori::addItem);
        if (prev != null) {
            cbArusKategori.setSelectedItem(prev);
        }
    }

    public void applyArusKasFilter(RowFilter<TableModel, Integer> filter) {
        if (arusKasTable != null) {
            arusKasTable.putClientProperty(EXTRA_FILTER, filter);
            refilter(arusKasTable);
        }
    }

    public void updateArusSummary(long masuk, long admin, long keluar, long bersih) {
        lblMasuk.setText(rupiah(masuk));
        lblAdmin.setText(rupiah(admin));
        lblKeluar.setText(rupiah(keluar));
        lblBersih.setText(rupiah(bersih));
        lblBersih.setForeground(bersih < 0 ? RED : DARK_TEXT);
    }

    public void clearArusSummary() {
        lblMasuk.setText("-");
        lblAdmin.setText("-");
        lblKeluar.setText("-");
        lblBersih.setText("-");
        lblBersih.setForeground(DARK_TEXT);
    }

    public void resetArusFilterInputs() {
        txtArusAwal.setText("2026-11-01");
        txtArusAkhir.setText("2026-12-31");
        cbArusJenis.setSelectedIndex(0);
        if (cbArusKategori.getItemCount() > 0) {
            cbArusKategori.setSelectedIndex(0);
        }
    }

    public void setTurnamenOptions(Set<String> names) {
        if (names.isEmpty()) {
            return;
        }
        Object prev = cbTurnamen.getSelectedItem();
        cbTurnamen.removeAllItems();
        names.forEach(cbTurnamen::addItem);
        if (prev != null && names.contains(prev.toString())) {
            cbTurnamen.setSelectedItem(prev);
        }
    }

    public void setKlasemenRows(List<Object[]> rows) {
        klasemenModel.setRowCount(0);
        for (Object[] r : rows) {
            klasemenModel.addRow(r);
        }
    }

    public void updateKompetisiStats(String jmlTim, String jmlMatch, String jmlGame, String pemuncak) {
        lblJmlTim.setText(jmlTim);
        lblJmlMatch.setText(jmlMatch);
        lblJmlGame.setText(jmlGame);
        lblPemuncak.setText(pemuncak);
    }

    public void clearKompetisiStats() {
        updateKompetisiStats("-", "-", "-", "-");
    }

    // ===== Dialog Helper =====

    public void showWarning(String message) {
        JOptionPane.showMessageDialog(this, message, "Peringatan", JOptionPane.WARNING_MESSAGE);
    }

    public void showInfo(String title, String message) {
        JOptionPane.showMessageDialog(this, message, title, JOptionPane.INFORMATION_MESSAGE);
    }

    public void showError(String title, String message) {
        JOptionPane.showMessageDialog(this, message, title, JOptionPane.ERROR_MESSAGE);
    }

    // ===== Getter Komponen & Input untuk Controller =====

    public JTable getArusKasTable() { return arusKasTable; }
    public JTable getKlasemenTable() { return klasemenTable; }
    public String getArusAwalInput() { return txtArusAwal.getText(); }
    public String getArusAkhirInput() { return txtArusAkhir.getText(); }
    public String getArusJenisInput() { return (String) cbArusJenis.getSelectedItem(); }
    public int getArusKategoriSelectedIndex() { return cbArusKategori.getSelectedIndex(); }
    public String getArusKategoriInput() { return (String) cbArusKategori.getSelectedItem(); }

    public JButton getBtnTerapkanFilter() { return btnTerapkanFilter; }
    public JButton getBtnResetFilter() { return btnResetFilter; }
    public JButton getBtnExportArusPdf() { return btnExportArusPdf; }

    public JComboBox<String> getCbTurnamen() { return cbTurnamen; }
    public String getSelectedTurnamen() { return (String) cbTurnamen.getSelectedItem(); }
    public JButton getBtnExportKompetisiPdf() { return btnExportKompetisiPdf; }
}
