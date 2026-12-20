package com.sipeka.client.view;

import com.formdev.flatlaf.FlatClientProperties;
import net.miginfocom.swing.MigLayout;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableModel;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.regex.Pattern;

/**
 * Kumpulan helper UI bersama (palet warna, kartu, JTable, renderer, pencarian)
 * agar tampilan KasPanel &amp; ReportPanel konsisten dengan MainFrame.
 */
final class UiKit {

    private UiKit() { }

    // ===== Palet warna (selaras dengan MainFrame) =====
    static final Color CONTENT_BG = new Color(0xF1F5F9);
    static final Color CARD_BG    = Color.WHITE;
    static final Color BORDER     = new Color(0xE2E8F0);
    static final Color TEXT_DARK  = new Color(0x0F172A);
    static final Color TEXT_MUTED = new Color(0x64748B);
    static final Color BLUE       = new Color(0x2563EB);
    static final Color GREEN      = new Color(0x059669);
    static final Color RED        = new Color(0xDC2626);
    static final Color AMBER      = new Color(0xD97706);
    static final Color PURPLE     = new Color(0x7C3AED);
    static final Color SELECTION  = new Color(0xDBEAFE);

    static final String FONT = "Segoe UI";

    /** Warna badge untuk setiap nilai status / jenis. */
    static final Map<String, Color> STATUS_COLORS = Map.ofEntries(
        Map.entry("AKTIF", GREEN), Map.entry("NONAKTIF", TEXT_MUTED),
        Map.entry("MASUK", GREEN), Map.entry("KELUAR", RED),
        Map.entry("TERVALIDASI", GREEN), Map.entry("PENDING", AMBER), Map.entry("MENUNGGU", AMBER), Map.entry("DITOLAK", RED),
        Map.entry("LOLOS PLAYOFFS", GREEN), Map.entry("ELIMINASI", RED),
        Map.entry("SELESAI", GREEN), Map.entry("LIVE", RED), Map.entry("TERJADWAL", BLUE)
    );

    private static final String SEARCH_FIELD = "sipeka.searchField";
    /** Client property JTable untuk filter tambahan (mis. filter periode laporan). */
    static final String EXTRA_FILTER = "sipeka.extraFilter";

    private static final DecimalFormatSymbols ID_SYMBOLS = DecimalFormatSymbols.getInstance(Locale.forLanguageTag("id-ID"));
    private static final DecimalFormat NUM = new DecimalFormat("#,##0", ID_SYMBOLS);
    private static final DecimalFormat PCT = new DecimalFormat("0.00", ID_SYMBOLS);

    // ===== Format angka =====
    static String rupiah(long v) {
        return (v < 0 ? "-Rp " : "Rp ") + NUM.format(Math.abs(v));
    }

    static String persen(double v) {
        return PCT.format(v) + " %";
    }

    static long parseRupiah(String s) {
        String digits = s == null ? "" : s.replaceAll("[^0-9]", "");
        return digits.isEmpty() ? 0 : Long.parseLong(digits);
    }

    // ===== Komponen dasar =====
    static JLabel label(String text, int style, int size, Color color) {
        JLabel l = new JLabel(text);
        l.setFont(new Font(FONT, style, size));
        l.setForeground(color);
        return l;
    }

    static JPanel card(String layout, String cols, String rows) {
        JPanel p = new JPanel(new MigLayout(layout, cols, rows));
        p.setBackground(CARD_BG);
        p.putClientProperty(FlatClientProperties.STYLE, "arc: 14");
        return p;
    }

    static JPanel transparent(String layout, String cols, String rows) {
        JPanel p = new JPanel(new MigLayout(layout, cols, rows));
        p.setOpaque(false);
        return p;
    }

    /** Wrapper isi tab: latar abu muda, padding 16, kolom tunggal. */
    static JPanel tabWrapper(String rows) {
        JPanel p = new JPanel(new MigLayout("fill, insets 16, gapy 14", "[grow]", rows));
        p.setBackground(CONTENT_BG);
        return p;
    }

    static JTabbedPane tabs() {
        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(new Font(FONT, Font.BOLD, 13));
        tabs.putClientProperty(FlatClientProperties.TABBED_PANE_TAB_TYPE, FlatClientProperties.TABBED_PANE_TAB_TYPE_CARD);
        tabs.putClientProperty(FlatClientProperties.TABBED_PANE_TAB_HEIGHT, 38);
        return tabs;
    }

    static JButton button(String text, Color bg) {
        JButton b = new JButton(text);
        b.setFont(new Font(FONT, Font.BOLD, 12));
        b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        if (bg != null) {
            b.setBackground(bg);
            b.setForeground(Color.WHITE);
        }
        b.putClientProperty(FlatClientProperties.STYLE, "margin: 6,14,6,14");
        return b;
    }

    static JTextField field(String text, String placeholder) {
        JTextField f = new JTextField(text);
        f.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, placeholder);
        return f;
    }

    static JLabel statValue() {
        return label("-", Font.BOLD, 20, TEXT_DARK);
    }

    /** Kartu ringkasan (KPI) dengan aksen garis kiri. */
    static JPanel statCard(String title, JLabel value, String sub, Color accent) {
        JPanel c = card("wrap 1, fillx, insets 12 16 12 16, gapy 3", "[grow,fill]", "[]");
        c.setBorder(BorderFactory.createMatteBorder(0, 4, 0, 0, accent));
        c.add(label(title, Font.BOLD, 12, TEXT_MUTED));
        c.add(value);
        c.add(label(sub, Font.PLAIN, 11, accent));
        return c;
    }

    // ===== JTable =====
    static DefaultTableModel model(String[] cols, Class<?>[] types) {
        return new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
            @Override public Class<?> getColumnClass(int c) { return types[c]; }
        };
    }

    static JTable table(TableModel m) {
        JTable t = new JTable(m) {
            // Isi penuh lebar layar; kolom boleh menyusut s.d. 80% lebar idealnya,
            // jika jendela lebih sempit lagi barulah muncul scroll horizontal.
            @Override public boolean getScrollableTracksViewportWidth() {
                Container p = getParent();
                return p == null || p.getWidth() >= getPreferredSize().width * 0.8;
            }
        };
        t.setAutoCreateRowSorter(true); // klik judul kolom => urutkan
        t.setRowHeight(34);
        t.setFont(new Font(FONT, Font.PLAIN, 13));
        t.getTableHeader().setFont(new Font(FONT, Font.BOLD, 12));
        t.getTableHeader().setReorderingAllowed(false);
        t.getTableHeader().putClientProperty(FlatClientProperties.STYLE, "height: 36");
        t.setShowHorizontalLines(true);
        t.setShowVerticalLines(false);
        t.setGridColor(BORDER);
        t.setSelectionBackground(SELECTION);
        t.setSelectionForeground(TEXT_DARK);
        t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        t.setFillsViewportHeight(true);
        return t;
    }

    static void widths(JTable t, int... w) {
        for (int i = 0; i < w.length && i < t.getColumnCount(); i++) {
            t.getColumnModel().getColumn(i).setPreferredWidth(w[i]);
        }
    }

    static void render(JTable t, TableCellRenderer r, int... cols) {
        for (int c : cols) t.getColumnModel().getColumn(c).setCellRenderer(r);
    }

    /** Renderer teks generik: format nilai, perataan, dan warna teks per nilai. */
    static TableCellRenderer textRenderer(Function<Object, String> fmt, int align, Function<Object, Color> fg) {
        return new DefaultTableCellRenderer() {
            { setHorizontalAlignment(align); }

            @Override
            public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean foc, int r, int c) {
                super.getTableCellRendererComponent(t, v == null ? "" : fmt.apply(v), sel, foc, r, c);
                setForeground(fg != null && v != null ? fg.apply(v) : TEXT_DARK);
                return this;
            }
        };
    }

    static TableCellRenderer centerRenderer() {
        return textRenderer(String::valueOf, SwingConstants.CENTER, null);
    }

    static TableCellRenderer rupiahRenderer(boolean colorize) {
        return textRenderer(
            v -> v instanceof Number n ? rupiah(n.longValue()) : String.valueOf(v),
            SwingConstants.RIGHT,
            v -> colorize && v instanceof Number n && n.longValue() < 0 ? RED : TEXT_DARK);
    }

    /** Renderer badge (pill) berwarna untuk kolom status / jenis. */
    static TableCellRenderer badgeRenderer() {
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
                g2.setColor(new Color(badge.getRed(), badge.getGreen(), badge.getBlue(), 38));
                g2.fillRoundRect(x, y, w, h, h, h);
                g2.dispose();
                getUI().paint(g, this); // gambar teks saja (latar sudah digambar)
            }
        };
    }

    /**
     * Kartu tabel: judul + subjudul, kolom pencarian, tombol aksi opsional,
     * JTable dalam JScrollPane, dan info jumlah baris.
     */
    static JPanel tableCard(String title, String subtitle, JTable table, JComponent... actions) {
        JPanel card = card("fill, insets 16 18 12 18, gapy 10", "[grow]", "[][grow][]");

        JPanel head = transparent("fillx, insets 0, gapx 8", "[grow]" + "[]".repeat(actions.length + 1), "[]");
        JPanel titles = transparent("wrap 1, insets 0, gapy 2", "[]", "[]");
        titles.add(label(title, Font.BOLD, 15, TEXT_DARK));
        titles.add(label(subtitle, Font.PLAIN, 12, TEXT_MUTED));
        head.add(titles, "growx");

        JTextField search = field("", "Cari data...");
        search.putClientProperty(FlatClientProperties.TEXT_FIELD_SHOW_CLEAR_BUTTON, true);
        head.add(search, "w 200!, aligny center");
        for (JComponent a : actions) head.add(a, "aligny center");
        card.add(head, "growx, wrap");

        JScrollPane sp = new JScrollPane(table);
        sp.setBorder(BorderFactory.createLineBorder(BORDER));
        card.add(sp, "grow, wrap");

        JLabel info = label("", Font.PLAIN, 11, TEXT_MUTED);
        card.add(info);

        Runnable update = () -> info.setText("Menampilkan " + table.getRowCount() + " dari "
            + table.getModel().getRowCount() + " data  •  Klik judul kolom untuk mengurutkan");
        table.getRowSorter().addRowSorterListener(e -> update.run());
        table.getModel().addTableModelListener(e -> SwingUtilities.invokeLater(update));
        update.run();

        table.putClientProperty(SEARCH_FIELD, search);
        search.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { refilter(table); }
            @Override public void removeUpdate(DocumentEvent e) { refilter(table); }
            @Override public void changedUpdate(DocumentEvent e) { refilter(table); }
        });
        return card;
    }

    /** Terapkan gabungan filter pencarian teks + filter tambahan (EXTRA_FILTER). */
    @SuppressWarnings("unchecked")
    static void refilter(JTable table) {
        if (!(table.getRowSorter() instanceof TableRowSorter<?>)) return;
        TableRowSorter<TableModel> sorter = (TableRowSorter<TableModel>) table.getRowSorter();
        List<RowFilter<TableModel, Integer>> filters = new ArrayList<>();
        if (table.getClientProperty(SEARCH_FIELD) instanceof JTextField f && !f.getText().isBlank()) {
            filters.add(RowFilter.regexFilter("(?i)" + Pattern.quote(f.getText().trim())));
        }
        if (table.getClientProperty(EXTRA_FILTER) instanceof RowFilter<?, ?> rf) {
            filters.add((RowFilter<TableModel, Integer>) rf);
        }
        sorter.setRowFilter(filters.isEmpty() ? null : RowFilter.andFilter(filters));
    }

    static int nextId(DefaultTableModel m) {
        int max = 0;
        for (int r = 0; r < m.getRowCount(); r++) max = Math.max(max, (Integer) m.getValueAt(r, 0));
        return max + 1;
    }

    /** Hapus baris terpilih (dengan konfirmasi). Kolom 1 dipakai sebagai nama data. */
    static boolean deleteSelected(Component parent, JTable t, String what) {
        int v = t.getSelectedRow();
        if (v < 0) {
            JOptionPane.showMessageDialog(parent, "Pilih data " + what + " yang akan dihapus terlebih dahulu.",
                "Hapus Data", JOptionPane.INFORMATION_MESSAGE);
            return false;
        }
        int r = t.convertRowIndexToModel(v);
        int ok = JOptionPane.showConfirmDialog(parent,
            "Hapus data " + what + " \"" + t.getModel().getValueAt(r, 1) + "\"?",
            "Konfirmasi Hapus", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (ok != JOptionPane.YES_OPTION) return false;
        ((DefaultTableModel) t.getModel()).removeRow(r);
        return true;
    }
}
