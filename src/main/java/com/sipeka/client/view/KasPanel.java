package com.sipeka.client.view;

import com.formdev.flatlaf.FlatClientProperties;
import com.sipeka.client.controller.KasController;
import com.sipeka.client.model.KasTransaksi;
import com.sipeka.client.model.KategoriKas;
import com.sipeka.client.model.MetodePembayaran;
import com.sipeka.client.model.ValidasiPembayaran;
import net.miginfocom.swing.MigLayout;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;
import java.awt.*;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import static com.sipeka.client.view.UiKit.*;

/**
 * Modul 5 — View Transaksi &amp; Kas (PIC: Azka).
 * <p>
 * Pure View (MVC): hanya membangun komponen Swing untuk 4 tab
 * (Metode Pembayaran, Kategori Kas, Validasi Pembayaran, Kas Transaksi).
 * Seluruh pemanggilan API, SwingWorker, validasi form, dan event listener
 * dikelola oleh {@link KasController}.
 */
public class KasPanel extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final long CONTOH_NOMINAL = 150_000;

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

    // ===== Table Models & Tables =====
    private final DefaultTableModel metodeModel = model(
            new String[]{"ID", "Nama Metode", "Beban Admin (%)", "Simulasi Biaya per Rp 150.000", "Status"},
            new Class<?>[]{Integer.class, String.class, Double.class, Long.class, String.class});
    private final DefaultTableModel kategoriModel = model(
            new String[]{"ID", "Nama Kategori", "Jenis", "Keterangan", "Jumlah Transaksi"},
            new Class<?>[]{Integer.class, String.class, String.class, String.class, Integer.class});
    private final DefaultTableModel validasiModel = model(
            new String[]{"ID", "No. Pembayaran", "Nama Tim", "Cabang", "Metode", "Tanggal Bayar", "Nominal", "Status", "Validator"},
            new Class<?>[]{Integer.class, String.class, String.class, String.class, String.class, String.class, Long.class, String.class, String.class});
    private final DefaultTableModel kasModel = model(
            new String[]{"ID", "No. Transaksi", "Tanggal & Waktu", "Kategori", "Metode",
                    "Keterangan", "Kas Masuk", "Kas Keluar", "Biaya Admin", "Nominal Bersih"},
            new Class<?>[]{Integer.class, String.class, String.class, String.class, String.class,
                    String.class, Long.class, Long.class, Long.class, Long.class});

    private JTable metodeTable;
    private JTable kategoriTable;
    private JTable validasiTable;
    private JTable kasTable;

    // ===== Komponen Tab 1: Metode Pembayaran =====
    private final JTextField txtMetodeNama = field("", "Contoh: Virtual Account BNI");
    private final JSpinner spMetodePersen = new JSpinner(new SpinnerNumberModel(0.0, 0.0, 10.0, 0.05));
    private final JComboBox<String> cbMetodeStatus = new JComboBox<>(new String[]{"AKTIF", "NONAKTIF"});
    private final JButton btnTambahMetode = button("Tambah", BLUE);
    private final JButton btnHapusMetode = button("Hapus", null);

    // ===== Komponen Tab 2: Kategori Kas =====
    private final JTextField txtKategoriNama = field("", "Contoh: Merchandise");
    private final JComboBox<String> cbKategoriJenis = new JComboBox<>(new String[]{"MASUK", "KELUAR"});
    private final JTextField txtKategoriKet = field("", "Keterangan singkat kategori");
    private final JButton btnTambahKategori = button("Tambah", BLUE);
    private final JButton btnHapusKategori = button("Hapus", null);

    // ===== Komponen Tab 3: Validasi Pembayaran =====
    private final JLabel lblValTotal = statValue();
    private final JLabel lblValOk = statValue();
    private final JLabel lblValWait = statValue();
    private final JLabel lblValReject = statValue();
    private final JButton btnValidasi = button("Validasi Pembayaran", GREEN);
    private final JButton btnTolak = button("Tolak", RED);

    // ===== Komponen Tab 4: Kas Transaksi =====
    private final JLabel lblKasMasuk = statValue();
    private final JLabel lblKasKeluar = statValue();
    private final JLabel lblKasSaldo = statValue();
    private final JTextField txtKasTanggal = field(LocalDate.now().toString(), "yyyy-MM-dd");
    private final JComboBox<String> cbKasKategori = new JComboBox<>();
    private final JComboBox<String> cbKasMetode = new JComboBox<>();
    private final JTextField txtKasKet = field("", "Contoh: Registrasi tim Delta Squad (MLBB)");
    private final JTextField txtKasNominal = field("", "150000");
    private final JButton btnSimpanKas = button("Simpan Transaksi", GREEN);
    private final JButton btnHapusKas = button("Hapus", null);

    private final transient KasController controller;

    public KasPanel() {
        initializeUI();
        this.controller = new KasController(this);
    }

    private void initializeUI() {
        setLayout(new MigLayout("fill, insets 20", "[grow]", "[grow]"));
        setBackground(DARK_BG);
        setOpaque(true);

        JTabbedPane tabs = createDarkTabs();
        tabs.addTab("Metode Pembayaran", createMetodeTab());
        tabs.addTab("Kategori Kas", createKategoriTab());
        tabs.addTab("Validasi Pembayaran", createValidasiTab());
        tabs.addTab("Kas Transaksi", createKasTransaksiTab());
        add(tabs, "grow");

        applyDarkStatLabel(lblValTotal);
        applyDarkStatLabel(lblValOk);
        applyDarkStatLabel(lblValWait);
        applyDarkStatLabel(lblValReject);
        applyDarkStatLabel(lblKasMasuk);
        applyDarkStatLabel(lblKasKeluar);
        applyDarkStatLabel(lblKasSaldo);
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

    private void styleDarkSpinner(JSpinner spinner) {
        spinner.putClientProperty(FlatClientProperties.STYLE, INPUT_STYLE);
        spinner.setForeground(DARK_TEXT);
        spinner.setBackground(DARK_SURFACE);
        // Styling text field editor melalui FlatLaf style yang sama
        Object editor = spinner.getEditor();
        if (editor instanceof JSpinner.NumberEditor ne) {
            JTextField tf = ne.getTextField();
            if (tf != null) {
                tf.putClientProperty(FlatClientProperties.STYLE, INPUT_STYLE);
                tf.setForeground(DARK_TEXT);
                tf.setBackground(DARK_SURFACE);
            }
        }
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

    private static TableCellRenderer darkTextRenderer(Function<Object, String> fmt, int align) {
        return new DefaultTableCellRenderer() {
            { setHorizontalAlignment(align); }

            @Override
            public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean foc, int r, int c) {
                super.getTableCellRendererComponent(t, v == null ? "" : fmt.apply(v), sel, foc, r, c);
                setForeground(DARK_TEXT);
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

    private JPanel createMetodeTab() {
        JPanel wrap = tabWrapper("[][grow]");
        styleDarkWrap(wrap);
        spMetodePersen.setEditor(new JSpinner.NumberEditor(spMetodePersen, "0.00"));
        styleDarkSpinner(spMetodePersen);
        styleDarkInput(txtMetodeNama);
        styleDarkComboBox(cbMetodeStatus);
        styleDarkSecondaryButton(btnHapusMetode);

        JPanel form = card("fillx, insets 14 18 14 18, gapx 10",
                "[pref!][0::, grow, fill]14[pref!][105:120:135, fill]14[pref!][125:140:155, fill]16[pref!][pref!]",
                "[center]");
        styleDarkCard(form);
        for (Component comp : form.getComponents()) {
            if (comp instanceof JLabel l) {
                l.setForeground(DARK_MUTED);
            }
        }
        form.add(new JLabel("Nama Metode:"));
        form.add(txtMetodeNama, "h 36!");
        form.add(new JLabel("Beban Admin (%):"));
        form.add(spMetodePersen, "h 36!");
        form.add(new JLabel("Status:"));
        form.add(cbMetodeStatus, "h 36!");
        form.add(btnTambahMetode, "h 36!");
        form.add(btnHapusMetode, "h 36!");

        styleDarkPrimaryButton(btnTambahMetode);

        metodeTable = table(metodeModel);
        styleDarkTable(metodeTable);
        render(metodeTable, darkCenterRenderer(), 0);
        render(metodeTable, darkTextRenderer(v -> persen(((Number) v).doubleValue()), SwingConstants.CENTER), 2);
        render(metodeTable, darkRupiahRenderer(false), 3);
        render(metodeTable, darkBadgeRenderer(), 4);
        widths(metodeTable, 50, 260, 130, 220, 110);

        wrap.add(form, "growx, wrap");
        JPanel tableCardPanel = tableCard("Daftar Metode Pembayaran",
                "Beban admin (%) otomatis dipotong dari setiap kas masuk sesuai metode yang dipilih", metodeTable);
        styleDarkTableCard(tableCardPanel);
        wrap.add(tableCardPanel, "grow");
        return wrap;
    }

    private JPanel createKategoriTab() {
        JPanel wrap = tabWrapper("[][grow]");
        styleDarkWrap(wrap);

        JPanel form = card("fillx, insets 14 18 14 18, gapx 10",
                "[pref!][140::, grow, fill]14[pref!][115:130:145, fill]14[pref!][160::, grow, fill]16[pref!][pref!]",
                "[center]");
        styleDarkCard(form);
        for (Component comp : form.getComponents()) {
            if (comp instanceof JLabel l) {
                l.setForeground(DARK_MUTED);
            }
        }
        form.add(new JLabel("Nama Kategori:"));
        form.add(txtKategoriNama, "h 36!");
        form.add(new JLabel("Jenis:"));
        form.add(cbKategoriJenis, "h 36!");
        form.add(new JLabel("Keterangan:"));
        form.add(txtKategoriKet, "h 36!");
        form.add(btnTambahKategori, "h 36!");
        form.add(btnHapusKategori, "h 36!");
        styleDarkSecondaryButton(btnHapusKategori);

        styleDarkPrimaryButton(btnTambahKategori);
        styleDarkInput(txtKategoriNama);
        styleDarkInput(txtKategoriKet);
        styleDarkComboBox(cbKategoriJenis);

        kategoriTable = table(kategoriModel);
        styleDarkTable(kategoriTable);
        render(kategoriTable, darkCenterRenderer(), 0, 4);
        render(kategoriTable, darkBadgeRenderer(), 2);
        widths(kategoriTable, 50, 210, 100, 340, 130);

        wrap.add(form, "growx, wrap");
        JPanel tableCardPanel = tableCard("Daftar Kategori Kas",
                "Jenis MASUK menambah saldo, jenis KELUAR mengurangi saldo kas panitia", kategoriTable);
        styleDarkTableCard(tableCardPanel);
        wrap.add(tableCardPanel, "grow");
        return wrap;
    }

    private JPanel createValidasiTab() {
        JPanel wrap = tabWrapper("[][][grow]");
        styleDarkWrap(wrap);

        JPanel stats = transparent("fillx, insets 0, gapx 14",
                "[0::, grow, fill, sg kpi][0::, grow, fill, sg kpi][0::, grow, fill, sg kpi][0::, grow, fill, sg kpi]", "[]");
        stats.add(createDarkKpiCard("Total Pengajuan", lblValTotal, "Bukti pembayaran registrasi", BLUE));
        stats.add(createDarkKpiCard("Tervalidasi", lblValOk, "Status tim otomatis LUNAS", GREEN));
        stats.add(createDarkKpiCard("Menunggu Validasi", lblValWait, "Perlu dicek bendahara", AMBER));
        stats.add(createDarkKpiCard("Ditolak", lblValReject, "Bukti bayar tidak valid", RED));

        validasiTable = table(validasiModel);
        styleDarkTable(validasiTable);
        render(validasiTable, darkCenterRenderer(), 0, 3, 5);
        render(validasiTable, darkRupiahRenderer(false), 6);
        render(validasiTable, darkBadgeRenderer(), 7);
        widths(validasiTable, 45, 150, 160, 80, 150, 110, 110, 125, 100);

        JPanel action = card("fillx, insets 12 18 12 18, gapx 12", "[0::, grow, fill][pref!][pref!]", "[center]");
        styleDarkCard(action);
        action.add(label("Pilih baris PENDING/MENUNGGU lalu klik Validasi: tim otomatis LUNAS & kas masuk tercatat.",
                Font.PLAIN, 12, DARK_MUTED), "growx, wmin 0");
        action.add(btnValidasi, "h 36!");
        action.add(btnTolak, "h 36!");
        styleDarkDangerButton(btnTolak);

        styleDarkSuccessButton(btnValidasi);

        wrap.add(stats, "growx, wrap");
        wrap.add(action, "growx, wrap");
        JPanel tableCardPanel = tableCard("Daftar Validasi Pembayaran",
                "Biaya registrasi: MLBB Rp 150.000 • Valorant Rp 200.000 per tim", validasiTable);
        styleDarkTableCard(tableCardPanel);
        wrap.add(tableCardPanel, "grow");
        return wrap;
    }

    private JPanel createKasTransaksiTab() {
        JPanel wrap = tabWrapper("[][][grow]");
        styleDarkWrap(wrap);

        JPanel stats = transparent("fillx, insets 0, gapx 14",
                "[0::, grow, fill, sg kpi][0::, grow, fill, sg kpi][0::, grow, fill, sg kpi]", "[]");
        stats.add(createDarkKpiCard("Total Kas Masuk", lblKasMasuk, "Registrasi, sponsorship & saldo awal", GREEN));
        stats.add(createDarkKpiCard("Total Kas Keluar + Biaya Admin", lblKasKeluar, "Operasional, hadiah & potongan admin", RED));
        stats.add(createDarkKpiCard("Saldo Kas Bersih", lblKasSaldo, "Khusus panitia (akses kas)", BLUE));

        JPanel form = card("fillx, insets 16 18 16 18, gapx 12, gapy 10",
                "[pref!][0::, grow, fill]14[pref!][0::, grow, fill]14[pref!][0::, grow, fill]",
                "[center][center][center]");
        styleDarkCard(form);
        for (Component comp : form.getComponents()) {
            if (comp instanceof JLabel l) {
                l.setForeground(DARK_MUTED);
            }
        }
        form.add(new JLabel("Tanggal:"));
        form.add(txtKasTanggal, "h 36!");
        form.add(new JLabel("Kategori:"));
        form.add(cbKasKategori, "h 36!");
        form.add(new JLabel("Metode:"));
        form.add(cbKasMetode, "h 36!, wrap");
        form.add(new JLabel("Keterangan:"));
        form.add(txtKasKet, "span 3, h 36!");
        form.add(new JLabel("Nominal (Rp):"));
        form.add(txtKasNominal, "h 36!, wrap");
        form.add(btnSimpanKas, "span 6, split 2, alignx right, h 36!");
        form.add(btnHapusKas, "h 36!");
        styleDarkSecondaryButton(btnHapusKas);

        styleDarkSuccessButton(btnSimpanKas);
        styleDarkInput(txtKasTanggal);
        styleDarkInput(txtKasKet);
        styleDarkInput(txtKasNominal);
        styleDarkComboBox(cbKasKategori);
        styleDarkComboBox(cbKasMetode);

        kasTable = table(kasModel);
        styleDarkTable(kasTable);
        render(kasTable, darkCenterRenderer(), 0, 2);
        render(kasTable, darkRupiahRenderer(false), 6, 7, 8);
        render(kasTable, darkRupiahRenderer(true), 9);
        widths(kasTable, 40, 170, 135, 160, 150, 290, 110, 105, 100, 120);

        wrap.add(stats, "growx, wrap");
        wrap.add(form, "growx, wrap");
        JPanel tableCardPanel = tableCard("Buku Kas Transaksi",
                "Nominal Bersih = Kas Masuk − Biaya Admin − Kas Keluar", kasTable);
        styleDarkTableCard(tableCardPanel);
        wrap.add(tableCardPanel, "grow");
        return wrap;
    }

    // ===== Delegasi reload untuk pemanggil luar (MainFrame / Realtime) =====

    public void reload() {
        controller.reload();
    }

    public KasController getController() {
        return controller;
    }

    // ===== Pembaruan tampilan (dipanggil oleh KasController di EDT) =====

    public void setMetodeRows(List<MetodePembayaran> items) {
        metodeModel.setRowCount(0);
        Object prevMetode = cbKasMetode.getSelectedItem();
        cbKasMetode.removeAllItems();
        for (MetodePembayaran m : items) {
            long simulasi = Math.round(CONTOH_NOMINAL * m.getBebanPersen() / 100.0);
            metodeModel.addRow(new Object[]{m.getId(), m.getKeterangan(), m.getBebanPersen(), simulasi, m.getStatusLabel()});
            if (m.isActive()) {
                cbKasMetode.addItem(m.getKeterangan());
            }
        }
        if (prevMetode != null) {
            cbKasMetode.setSelectedItem(prevMetode);
        }
    }

    public void setKategoriRows(List<KategoriKas> items, Map<String, Integer> usageCounts) {
        kategoriModel.setRowCount(0);
        Object prevKategori = cbKasKategori.getSelectedItem();
        cbKasKategori.removeAllItems();
        for (KategoriKas k : items) {
            int count = usageCounts.getOrDefault(k.getNamaKategori(), 0);
            kategoriModel.addRow(new Object[]{k.getId(), k.getNamaKategori(), k.getJenis(), k.getKeterangan(), count});
            cbKasKategori.addItem(k.getNamaKategori());
        }
        if (prevKategori != null) {
            cbKasKategori.setSelectedItem(prevKategori);
        }
    }

    public void setValidasiRows(List<ValidasiPembayaran> items) {
        validasiModel.setRowCount(0);
        for (ValidasiPembayaran v : items) {
            validasiModel.addRow(new Object[]{
                    v.getId(),
                    v.getNoPembayaran(),
                    v.getNamaTim(),
                    v.getCabangGame(),
                    v.getMetodeBayar(),
                    v.getTanggalBayar(),
                    Math.round(v.getNominal()),
                    v.getStatusValidasi(),
                    v.getValidator()
            });
        }
    }

    public void setKasRows(List<KasTransaksi> items) {
        kasModel.setRowCount(0);
        for (KasTransaksi t : items) {
            kasModel.addRow(new Object[]{
                    t.getId(),
                    t.getNoTransaksi(),
                    t.getTanggalWaktu(),
                    t.getNamaKategori(),
                    t.getMetodePembayaran(),
                    t.getKeterangan(),
                    Math.round(t.getKasMasuk()),
                    Math.round(t.getKasKeluar()),
                    Math.round(t.getBiayaAdmin()),
                    Math.round(t.getNominalBersih())
            });
        }
    }

    public void updateValidasiStats(int total, int tervalidasi, int menunggu, int ditolak) {
        lblValTotal.setText(total + " Pengajuan");
        lblValOk.setText(tervalidasi + " Tim");
        lblValWait.setText(menunggu + " Tim");
        lblValReject.setText(ditolak + " Tim");
    }

    public void updateKasStats(long totalMasuk, long totalKeluarPlusAdmin, long saldoBersih) {
        lblKasMasuk.setText(rupiah(totalMasuk));
        lblKasKeluar.setText(rupiah(totalKeluarPlusAdmin));
        lblKasSaldo.setText(rupiah(saldoBersih));
        lblKasSaldo.setForeground(saldoBersih < 0 ? RED : DARK_TEXT);
    }

    public void clearMetodeForm() {
        txtMetodeNama.setText("");
        spMetodePersen.setValue(0.0);
    }

    public void clearKategoriForm() {
        txtKategoriNama.setText("");
        txtKategoriKet.setText("");
    }

    public void clearKasForm() {
        txtKasKet.setText("");
        txtKasNominal.setText("");
    }

    // ===== Dialog Helper =====

    public void showWarning(String message) {
        JOptionPane.showMessageDialog(this, message, "Peringatan", JOptionPane.WARNING_MESSAGE);
    }

    public void showInfo(String title, String message) {
        JOptionPane.showMessageDialog(this, message, title, JOptionPane.INFORMATION_MESSAGE);
    }

    public boolean confirmAction(String title, String message) {
        return JOptionPane.showConfirmDialog(this, message, title,
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE) == JOptionPane.YES_OPTION;
    }

    // ===== Seleksi Baris Tabel (indeks model) =====

    public int getSelectedMetodeModelRow() {
        return selectedModelRow(metodeTable);
    }

    public int getSelectedKategoriModelRow() {
        return selectedModelRow(kategoriTable);
    }

    public int getSelectedValidasiModelRow() {
        return selectedModelRow(validasiTable);
    }

    public int getSelectedKasModelRow() {
        return selectedModelRow(kasTable);
    }

    private static int selectedModelRow(JTable table) {
        int viewRow = table != null ? table.getSelectedRow() : -1;
        return viewRow >= 0 ? table.convertRowIndexToModel(viewRow) : -1;
    }

    // ===== Getter Input Form =====

    public String getMetodeNamaInput() { return txtMetodeNama.getText(); }
    public double getMetodePersenInput() { return ((Number) spMetodePersen.getValue()).doubleValue(); }
    public String getMetodeStatusInput() { return (String) cbMetodeStatus.getSelectedItem(); }

    public String getKategoriNamaInput() { return txtKategoriNama.getText(); }
    public String getKategoriJenisInput() { return (String) cbKategoriJenis.getSelectedItem(); }
    public String getKategoriKetInput() { return txtKategoriKet.getText(); }

    public String getKasTanggalInput() { return txtKasTanggal.getText(); }
    public String getKasKategoriInput() { return (String) cbKasKategori.getSelectedItem(); }
    public String getKasMetodeInput() { return (String) cbKasMetode.getSelectedItem(); }
    public String getKasKetInput() { return txtKasKet.getText(); }
    public String getKasNominalInput() { return txtKasNominal.getText(); }

    // ===== Getter Tombol untuk Listener Controller =====

    public JButton getBtnTambahMetode() { return btnTambahMetode; }
    public JButton getBtnHapusMetode() { return btnHapusMetode; }
    public JButton getBtnTambahKategori() { return btnTambahKategori; }
    public JButton getBtnHapusKategori() { return btnHapusKategori; }
    public JButton getBtnValidasi() { return btnValidasi; }
    public JButton getBtnTolak() { return btnTolak; }
    public JButton getBtnSimpanKas() { return btnSimpanKas; }
    public JButton getBtnHapusKas() { return btnHapusKas; }
}
