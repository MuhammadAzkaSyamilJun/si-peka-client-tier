package com.sipeka.client.view;

import com.formdev.flatlaf.FlatClientProperties;
import com.sipeka.client.model.CabangGame;
import com.sipeka.client.model.PengaturanTurnamen;
import com.sipeka.client.util.UiTheme;
import com.sipeka.client.view.component.ReadOnlyTableModel;
import com.sipeka.client.view.component.UiFactory;
import net.miginfocom.swing.MigLayout;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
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
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableColumnModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Rectangle;
import java.util.List;
import java.util.Objects;

/**
 * Modul 4 — View Pengaturan Turnamen &amp; WebSocket (MVC):
 * hanya menyusun komponen UI (tabel ringkas 6 kolom + form 3 sub-bagian terstruktur)
 * serta menyediakan method pembaruan tabel/form dan getter input untuk
 * {@link com.sipeka.client.controller.PengaturanController}.
 */
public class PengaturanPanel extends JPanel {
    private static final long serialVersionUID = 1L;

    private static final String[] COLUMNS = {
            "GAME", "NAMA TURNAMEN", "POIN (W/D/L)", "FORMAT BO", "TOP PLAYOFF", "WEBSOCKET"
    };

    private static final Color TABLE_HEADER_BG = new Color(0xF3F4F6);
    private static final Color TABLE_HEADER_FG = new Color(0x374151);
    private static final Color TABLE_BORDER = new Color(0xE5E7EB);
    private static final Color TABLE_ZEBRA_BG = new Color(0xF9FAFB);
    private static final Color SECTION_TITLE_FG = new Color(0x475569);

    private final JLabel lblStatus = UiFactory.createMuted("Memuat pengaturan turnamen...");
    private final JButton btnRefresh = UiFactory.createPrimaryButton("Muat Ulang");
    private final JButton btnReset = UiFactory.createSecondaryButton("Mode Tambah Baru");
    private final JButton btnHapus = UiFactory.createDangerButton("Hapus");
    private final JButton btnSimpan = UiFactory.createPrimaryButton("Simpan Baru");

    private final ReadOnlyTableModel tableModel = new ReadOnlyTableModel(COLUMNS);
    private final JTable table = configureTable(new JTable(tableModel));

    private final JTextField txtNamaTurnamen = UiFactory.createTextField("Nama turnamen...");
    private final JComboBox<CabangGame> cmbGame = new JComboBox<>();
    private final JSpinner spPoinMenang = new JSpinner(new SpinnerNumberModel(3, 0, 10, 1));
    private final JSpinner spPoinSeri = new JSpinner(new SpinnerNumberModel(1, 0, 10, 1));
    private final JSpinner spPoinKalah = new JSpinner(new SpinnerNumberModel(0, 0, 10, 1));
    private final JSpinner spBoLiga = new JSpinner(new SpinnerNumberModel(3, 1, 9, 2));
    private final JSpinner spBoPlayoff = new JSpinner(new SpinnerNumberModel(5, 1, 9, 2));
    private final JSpinner spTopPlayoff = new JSpinner(new SpinnerNumberModel(4, 2, 16, 1));
    private final JTextField txtWsHost = UiFactory.createTextField("127.0.0.1");
    private final JSpinner spWsPort = new JSpinner(new SpinnerNumberModel(3000, 1024, 65535, 1));

    private JScrollPane tableScroll;
    private boolean editMode;

    public PengaturanPanel() {
        initializeUI();
    }

    private void initializeUI() {
        spWsPort.setEditor(new JSpinner.NumberEditor(spWsPort, "#"));
        btnHapus.setEnabled(false);
        btnHapus.setBackground(new Color(0xFEE2E2));
        btnHapus.setForeground(new Color(0xB91C1C));
        btnHapus.putClientProperty(FlatClientProperties.STYLE, "font: bold; borderColor: #FECACA");

        ScrollableContentPanel content = new ScrollableContentPanel();
        content.setLayout(new MigLayout("fillx, wrap 1, insets 16, gapy 12", "[grow,fill]", "[][][]"));
        content.setOpaque(false);
        content.add(buildHeaderCard(), "growx");
        content.add(buildTableCard(), "growx");
        content.add(buildFormCard(), "growx");

        JScrollPane outerScroll = new JScrollPane(content,
                ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        outerScroll.setBorder(BorderFactory.createEmptyBorder());
        outerScroll.setOpaque(false);
        outerScroll.getViewport().setOpaque(false);
        outerScroll.getVerticalScrollBar().setUnitIncrement(20);

        if (tableScroll != null) {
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

        setLayout(new BorderLayout());
        setOpaque(false);
        add(outerScroll, BorderLayout.CENTER);
    }

    private JPanel buildHeaderCard() {
        JPanel header = UiFactory.createCard(new MigLayout("fillx, insets 14 18 14 18", "[grow][]", "[]"));
        JPanel titleBox = new JPanel(new MigLayout("wrap 1, insets 0, gapy 2"));
        titleBox.setOpaque(false);
        titleBox.add(UiFactory.createTitle("Pengaturan Turnamen & Server WebSocket"));
        titleBox.add(lblStatus);

        header.add(titleBox, "growx");
        header.add(btnRefresh, "aligny center");
        return header;
    }

    private JPanel buildTableCard() {
        JPanel card = UiFactory.createCard(new MigLayout("fillx, wrap 1, insets 16 18 16 18, gapy 10", "[grow,fill]", "[][]"));
        card.add(UiFactory.createLabel("Konfigurasi Turnamen Aktif (Klik baris untuk menyunting)", "h4", UiTheme.TEXT_DARK));

        tableScroll = new JScrollPane(table);
        tableScroll.setBorder(BorderFactory.createLineBorder(TABLE_BORDER));
        tableScroll.getViewport().setBackground(Color.WHITE);
        // Cukup untuk ~4-5 baris agar tidak menyisakan ruang putih kosong berlebih
        card.add(tableScroll, "growx, h 175:210:235");
        return card;
    }

    private JPanel buildFormCard() {
        JPanel card = UiFactory.createCard(new MigLayout("fillx, wrap 1, insets 16 18 16 18, gapy 12", "[grow,fill]", "[][][][][]"));
        card.add(UiFactory.createLabel("Detail Pengaturan Turnamen", "h4", UiTheme.TEXT_DARK));

        card.add(buildInfoSection(), "growx");
        card.add(buildRulesSection(), "growx");
        card.add(buildWebSocketSection(), "growx");

        JPanel actions = new JPanel(new MigLayout("fillx, insets 6 0 0 0, gapx 8", "[grow][][][]", "[]"));
        actions.setOpaque(false);
        actions.add(new JLabel());
        actions.add(btnReset);
        actions.add(btnHapus);
        actions.add(btnSimpan);
        card.add(actions, "growx");
        return card;
    }

    private JPanel buildInfoSection() {
        JPanel section = createSectionPanel("Informasi Turnamen");
        JPanel fields = new JPanel(new MigLayout(
                "fillx, insets 0, gapx 14, gapy 6",
                "[grow,fill][250!]",
                "[][]"));
        fields.setOpaque(false);

        fields.add(createFieldLabel("Nama Turnamen"));
        fields.add(createFieldLabel("Game"), "wrap");
        fields.add(txtNamaTurnamen, "growx");
        fields.add(cmbGame, "growx");

        section.add(fields, "growx");
        return section;
    }

    private JPanel buildRulesSection() {
        JPanel section = createSectionPanel("Aturan Poin & Format");
        JPanel fields = new JPanel(new MigLayout(
                "fillx, insets 0, gapx 16, gapy 6",
                "[grow,fill,sg rule][grow,fill,sg rule][grow,fill,sg rule]",
                "[][][][]"));
        fields.setOpaque(false);

        fields.add(createFieldLabel("Poin Menang"));
        fields.add(createFieldLabel("Poin Seri"));
        fields.add(createFieldLabel("Poin Kalah"), "wrap");
        fields.add(spPoinMenang, "growx");
        fields.add(spPoinSeri, "growx");
        fields.add(spPoinKalah, "growx, wrap 10");

        fields.add(createFieldLabel("BO Liga"));
        fields.add(createFieldLabel("BO Playoff"));
        fields.add(createFieldLabel("Top Lolos Playoff"), "wrap");
        fields.add(spBoLiga, "growx");
        fields.add(spBoPlayoff, "growx");
        fields.add(spTopPlayoff, "growx");

        section.add(fields, "growx");
        return section;
    }

    private JPanel buildWebSocketSection() {
        JPanel section = createSectionPanel("Konfigurasi Server WebSocket");
        JPanel fields = new JPanel(new MigLayout(
                "fillx, insets 0, gapx 16, gapy 6",
                "[grow,fill][180!]",
                "[][]"));
        fields.setOpaque(false);

        fields.add(createFieldLabel("WS Host"));
        fields.add(createFieldLabel("WS Port"), "wrap");
        fields.add(txtWsHost, "growx");
        fields.add(spWsPort, "growx");

        section.add(fields, "growx");
        return section;
    }

    private static JPanel createSectionPanel(String title) {
        JPanel section = new JPanel(new MigLayout("fillx, wrap 1, insets 4 0 2 0, gapy 6", "[grow,fill]", "[][]"));
        section.setOpaque(false);

        JPanel header = new JPanel(new MigLayout("fillx, insets 0, gapx 10", "[][grow,fill]", "[center]"));
        header.setOpaque(false);
        JLabel lbl = new JLabel(title);
        lbl.setFont(lbl.getFont().deriveFont(Font.BOLD, 12f));
        lbl.setForeground(SECTION_TITLE_FG);
        JSeparator separator = new JSeparator();
        separator.setForeground(TABLE_BORDER);
        header.add(lbl);
        header.add(separator, "growx");

        section.add(header, "growx");
        return section;
    }

    private static JLabel createFieldLabel(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(lbl.getFont().deriveFont(Font.PLAIN, 12f));
        lbl.setForeground(UiTheme.TEXT_DARK);
        return lbl;
    }

    // ===== Method pembaruan tampilan (dipanggil Controller) =====

    public void setStatus(String message, Color color) {
        lblStatus.setText(message);
        lblStatus.setForeground(color);
    }

    public void setRefreshEnabled(boolean enabled) {
        btnRefresh.setEnabled(enabled);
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
    }

    public void selectGameById(int idGame) {
        UiFactory.selectById(cmbGame, idGame);
    }

    public void setPengaturanList(List<PengaturanTurnamen> list) {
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
                p.getPoinMenang() + " / " + p.getPoinSeri() + " / " + p.getPoinKalah(),
                "Liga BO" + p.getBoLiga() + " • PO BO" + p.getBoPlayoff(),
                "Top " + p.getTopLolosPlayoff(),
                safe(p.getWsHost()) + ":" + p.getWsPort()
        };
    }

    public int getSelectedModelRowIndex() {
        int viewRow = table.getSelectedRow();
        return viewRow < 0 ? -1 : table.convertRowIndexToModel(viewRow);
    }

    public void fillForm(PengaturanTurnamen entry) {
        UiFactory.selectById(cmbGame, entry.getIdGame());
        txtNamaTurnamen.setText(entry.getNamaTurnamen() != null ? entry.getNamaTurnamen() : "");
        spPoinMenang.setValue(clamp(entry.getPoinMenang(), 0, 10));
        spPoinSeri.setValue(clamp(entry.getPoinSeri(), 0, 10));
        spPoinKalah.setValue(clamp(entry.getPoinKalah(), 0, 10));
        spBoLiga.setValue(clamp(entry.getBoLiga(), 1, 9));
        spBoPlayoff.setValue(clamp(entry.getBoPlayoff(), 1, 9));
        spTopPlayoff.setValue(clamp(entry.getTopLolosPlayoff(), 2, 16));
        txtWsHost.setText(entry.getWsHost() != null ? entry.getWsHost() : "127.0.0.1");
        spWsPort.setValue(clamp(entry.getWsPort(), 1024, 65535));
        setEditMode(true);
    }

    public void clearFormForCreate() {
        table.clearSelection();
        if (cmbGame.getItemCount() > 0) {
            cmbGame.setSelectedIndex(0);
        }
        txtNamaTurnamen.setText("");
        spPoinMenang.setValue(3);
        spPoinSeri.setValue(1);
        spPoinKalah.setValue(0);
        spBoLiga.setValue(3);
        spBoPlayoff.setValue(5);
        spTopPlayoff.setValue(4);
        txtWsHost.setText("127.0.0.1");
        spWsPort.setValue(3000);
        setEditMode(false);
        txtNamaTurnamen.requestFocusInWindow();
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

    // ===== Registrasi aksi, fokus, & getter nilai input untuk Controller =====

    public void onRefresh(Runnable action) {
        Objects.requireNonNull(action, "action");
        btnRefresh.addActionListener(e -> action.run());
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
            if (!e.getValueIsAdjusting()) {
                action.run();
            }
        });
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

    // ===== Styling Tabel Seragam =====

    private static JTable configureTable(JTable table) {
        table.setAutoCreateRowSorter(true);
        table.setFillsViewportHeight(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(40);
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setGridColor(TABLE_BORDER);
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setBackground(Color.WHITE);

        JTableHeader header = table.getTableHeader();
        header.setReorderingAllowed(false);
        header.setPreferredSize(new Dimension(header.getPreferredSize().width, 36));
        header.setDefaultRenderer(new PengaturanHeaderRenderer());

        PengaturanCellRenderer cellRenderer = new PengaturanCellRenderer();
        TableColumnModel cols = table.getColumnModel();
        for (int i = 0; i < cols.getColumnCount(); i++) {
            cols.getColumn(i).setCellRenderer(cellRenderer);
        }

        cols.getColumn(0).setMinWidth(70);
        cols.getColumn(0).setPreferredWidth(80);
        cols.getColumn(0).setMaxWidth(95);

        cols.getColumn(1).setMinWidth(220);
        cols.getColumn(1).setPreferredWidth(300);

        cols.getColumn(2).setMinWidth(100);
        cols.getColumn(2).setPreferredWidth(115);
        cols.getColumn(2).setMaxWidth(135);

        cols.getColumn(3).setMinWidth(125);
        cols.getColumn(3).setPreferredWidth(140);
        cols.getColumn(3).setMaxWidth(165);

        cols.getColumn(4).setMinWidth(95);
        cols.getColumn(4).setPreferredWidth(105);
        cols.getColumn(4).setMaxWidth(125);

        cols.getColumn(5).setMinWidth(135);
        cols.getColumn(5).setPreferredWidth(155);
        cols.getColumn(5).setMaxWidth(185);
        return table;
    }

    private static final class PengaturanHeaderRenderer extends DefaultTableCellRenderer {
        private static final long serialVersionUID = 1L;

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            super.getTableCellRendererComponent(table, value, false, false, row, column);
            setBackground(TABLE_HEADER_BG);
            setForeground(TABLE_HEADER_FG);
            setFont(getFont().deriveFont(Font.BOLD, 11.5f));
            setHorizontalAlignment(column == 1 ? SwingConstants.LEFT : SwingConstants.CENTER);
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, TABLE_BORDER),
                    BorderFactory.createEmptyBorder(0, 10, 0, 10)
            ));
            setOpaque(true);
            return this;
        }
    }

    private static final class PengaturanCellRenderer extends DefaultTableCellRenderer {
        private static final long serialVersionUID = 1L;

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            super.getTableCellRendererComponent(table, value, isSelected, false, row, column);
            if (isSelected) {
                setBackground(table.getSelectionBackground());
                setForeground(table.getSelectionForeground());
            } else {
                setBackground(row % 2 == 1 ? TABLE_ZEBRA_BG : Color.WHITE);
                setForeground(column == 0 || column == 1 ? UiTheme.TEXT_DARK : new Color(0x475569));
            }
            setHorizontalAlignment(column == 1 ? SwingConstants.LEFT : SwingConstants.CENTER);
            setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
            boolean bold = column == 0 || column == 1;
            setFont(table.getFont().deriveFont(bold ? Font.BOLD : Font.PLAIN, 13f));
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

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private static String safe(String text) {
        return text != null && !text.isBlank() ? text : "-";
    }
}
