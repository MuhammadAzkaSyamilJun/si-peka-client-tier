package com.sipeka.client.view.component;

import com.sipeka.client.model.Identifiable;
import com.sipeka.client.util.UiTheme;
import net.miginfocom.swing.MigLayout;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSeparator;
import javax.swing.JTable;
import javax.swing.JViewport;
import javax.swing.ListSelectionModel;
import javax.swing.RowFilter;
import javax.swing.RowSorter;
import javax.swing.ScrollPaneConstants;
import javax.swing.Scrollable;
import javax.swing.SwingUtilities;
import javax.swing.table.TableColumn;
import javax.swing.table.TableColumnModel;
import javax.swing.table.TableModel;
import javax.swing.table.TableRowSorter;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.LayoutManager;
import java.awt.Rectangle;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;

/**
 * View dasar untuk satu tab CRUD (pola MVC murni) bergaya web dashboard SaaS:
 * kartu putih bersih dengan border halus, form top-aligned, tombol aksi berwarna semantik,
 * toolbar pencarian/filter, JTable modern (36px row, hover #EFF6FF, pill status), dan status bar.
 * <p>
 * Kelas ini sama sekali tidak memanggil API, Service, maupun SwingWorker.
 *
 * @param <T> tipe model entitas yang ditampilkan pada tabel & form
 */
public abstract class AbstractCrudTab<T extends Identifiable> extends JPanel {
    private static final long serialVersionUID = 1L;

    private static final String CARD_LAYOUT = "fill, wrap 1, insets 22 24 18 24, gapy 12, hidemode 3";
    private static final String CARD_COLUMNS = "[grow,fill]";
    private static final String CARD_ROWS = "[][][][][][grow,fill][]";

    private FormPanel formPanel;
    private final CrudButtonBar buttonBar = new CrudButtonBar();
    private final JPanel toolbarPanel = new JPanel(new MigLayout("fillx, insets 8 12 8 12, gapx 10"));
    private final ReadOnlyTableModel tableModel;
    private final JTable table;
    private JScrollPane tableScroll;
    private final JLabel lblTitle;
    private final JLabel lblSubtitle;
    private final JLabel lblStatus = new JLabel(" ");
    private int activeSelectedViewRow = -1;
    private boolean deselectOnRelease;

    protected AbstractCrudTab(String title, String[] columns) {
        this(title, "Kelola data melalui formulir di bawah atau klik baris tabel untuk menyunting.", columns);
    }

    protected AbstractCrudTab(String title, String subtitle, String[] columns) {
        this.tableModel = new ReadOnlyTableModel(columns);
        this.table = new JTable(tableModel);
        this.lblTitle = UiFactory.createTitle(title);
        this.lblSubtitle = UiFactory.createMuted(subtitle);
    }

    protected void initializeUI() {
        setLayout(new MigLayout("fill, insets 14 4 4 4", "[grow,fill]", "[grow,fill]"));
        setOpaque(false);

        formPanel = createFormPanel();
        buildForm(formPanel);

        toolbarPanel.setBackground(UiTheme.BG_LIGHT);
        toolbarPanel.setBorder(BorderFactory.createLineBorder(UiTheme.BORDER));
        buildToolbar(toolbarPanel);
        toolbarPanel.setVisible(toolbarPanel.getComponentCount() > 0);

        table.setAutoCreateRowSorter(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        UiFactory.styleTable(table);
        StatusCellRenderer statusRenderer = new StatusCellRenderer();
        for (int column : statusColumns()) {
            table.getColumnModel().getColumn(column).setCellRenderer(statusRenderer);
        }
        configureTableColumnWidths(table);

        lblStatus.setFont(UiTheme.FONT_SMALL);
        lblStatus.setForeground(UiTheme.TEXT_MUTED);

        JPanel headerBox = new JPanel(new MigLayout("wrap 1, insets 0, gapy 2", "[grow,fill]"));
        headerBox.setOpaque(false);
        headerBox.add(lblTitle);
        headerBox.add(lblSubtitle);

        JSeparator divider = new JSeparator();
        divider.setForeground(UiTheme.BORDER);

        tableScroll = UiFactory.createTableScrollPane(table);
        tableScroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        tableScroll.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED);
        tableScroll.getViewport().addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                updateTableResizeMode();
            }
        });

        JPanel card = UiFactory.createCard(new MigLayout(CARD_LAYOUT, CARD_COLUMNS, CARD_ROWS));
        card.add(headerBox);
        card.add(formPanel);
        card.add(buttonBar);
        card.add(divider, "gapy 2 2");
        card.add(toolbarPanel);
        card.add(tableScroll, "hmin 280, grow, push");
        card.add(lblStatus);

        ScrollableWrapper wrapper = new ScrollableWrapper(new MigLayout("fill, insets 0", "[grow,fill]", "[grow,fill]"));
        wrapper.setOpaque(false);
        wrapper.add(card);

        JScrollPane outerScroll = new JScrollPane(wrapper,
                ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        outerScroll.setBorder(BorderFactory.createEmptyBorder());
        outerScroll.setOpaque(false);
        outerScroll.getViewport().setOpaque(false);
        outerScroll.getVerticalScrollBar().setUnitIncrement(16);
        add(outerScroll);

        installTableDeselectBehavior();
        installResponsiveListener();
        updateTableResizeMode();
    }

    private void installTableDeselectBehavior() {
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                activeSelectedViewRow = table.getSelectedRow();
            }
        });
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                if (!SwingUtilities.isLeftMouseButton(e)) {
                    deselectOnRelease = false;
                    return;
                }
                int clickedRow = table.rowAtPoint(e.getPoint());
                deselectOnRelease = clickedRow >= 0 && clickedRow == activeSelectedViewRow;
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                if (deselectOnRelease) {
                    deselectOnRelease = false;
                    table.clearSelection();
                    activeSelectedViewRow = -1;
                    clearForm();
                    setEditMode(false);
                }
            }
        });
    }

    private static final class ScrollableWrapper extends JPanel implements Scrollable {
        private static final long serialVersionUID = 1L;

        ScrollableWrapper(LayoutManager layout) {
            super(layout);
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
            return 16;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
            return 64;
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return getParent() != null && getParent().getHeight() > getPreferredSize().height;
        }
    }

    private void installResponsiveListener() {
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                updateResponsiveColumns();
            }
        });
    }

    protected void updateResponsiveColumns() {
        if (formPanel == null || getWidth() <= 0) {
            return;
        }
        int width = getWidth();
        int desktopCols = formPanel.getDesktopColumns();
        int targetCols;
        if (width <= 520) {
            targetCols = 1;
        } else if (width <= 700) {
            targetCols = desktopCols <= 2 ? 1 : 2;
        } else {
            targetCols = desktopCols;
        }
        formPanel.setColumns(targetCols);
        updateTableResizeMode();
    }

    /**
     * Menyesuaikan mode resize JTable secara otomatis:
     * penuh 100% jika lebar viewport >= total minWidth kolom, atau scroll horizontal jika lebih sempit.
     */
    protected void updateTableResizeMode() {
        int viewportWidth = tableScroll != null ? tableScroll.getViewport().getWidth() : 0;
        if (viewportWidth <= 0 && table.getParent() instanceof JViewport viewport) {
            viewportWidth = viewport.getWidth();
        }
        if (viewportWidth <= 0) {
            viewportWidth = getWidth();
        }
        if (viewportWidth <= 0) {
            return;
        }
        TableColumnModel columnModel = table.getColumnModel();
        int minTotalWidth = 0;
        for (int i = 0; i < columnModel.getColumnCount(); i++) {
            TableColumn col = columnModel.getColumn(i);
            int colMin = col.getMinWidth();
            minTotalWidth += colMin > 15 ? colMin : col.getPreferredWidth();
        }
        int targetMode = viewportWidth >= minTotalWidth
                ? JTable.AUTO_RESIZE_SUBSEQUENT_COLUMNS
                : JTable.AUTO_RESIZE_OFF;
        if (table.getAutoResizeMode() != targetMode) {
            table.setAutoResizeMode(targetMode);
        }
    }

    /** Subclass dapat menyesuaikan jumlah kolom grid form (default: 3 kolom). */
    protected FormPanel createFormPanel() {
        return new FormPanel(3);
    }

    // ===== Method pembaruan tampilan (dipanggil oleh Controller di EDT) =====

    public void setTableData(List<T> data) {
        RowSorter<? extends TableModel> sorter = table.getRowSorter();
        if (sorter != null) {
            table.setRowSorter(null);
        }
        try {
            tableModel.setRowCount(0);
            if (data != null && !data.isEmpty()) {
                for (T item : data) {
                    tableModel.addRow(toRow(item));
                }
            }
        } finally {
            if (sorter != null) {
                table.setRowSorter(sorter);
            }
        }
    }

    public void appendTableData(List<T> chunk) {
        if (chunk == null || chunk.isEmpty()) {
            return;
        }
        RowSorter<? extends TableModel> sorter = table.getRowSorter();
        if (sorter != null) {
            table.setRowSorter(null);
        }
        try {
            for (T item : chunk) {
                tableModel.addRow(toRow(item));
            }
        } finally {
            if (sorter != null) {
                table.setRowSorter(sorter);
            }
        }
    }

    public void clearTable() {
        tableModel.setRowCount(0);
    }

    public void clearSelection() {
        table.clearSelection();
    }

    public int getSelectedModelRowIndex() {
        int viewRow = table.getSelectedRow();
        return viewRow < 0 ? -1 : table.convertRowIndexToModel(viewRow);
    }

    public int getVisibleRowCount() {
        return table.getRowCount();
    }

    @SuppressWarnings("unchecked")
    public void applyRowFilter(RowFilter<TableModel, Integer> filter) {
        RowSorter<? extends TableModel> sorter = table.getRowSorter();
        if (sorter instanceof TableRowSorter<?>) {
            ((TableRowSorter<TableModel>) sorter).setRowFilter(filter);
        }
    }

    public void setEditMode(boolean editing) {
        buttonBar.setEditMode(editing);
    }

    public void setBusy(boolean busy, String statusMessage) {
        buttonBar.setBusy(busy);
        setCursor(Cursor.getPredefinedCursor(busy ? Cursor.WAIT_CURSOR : Cursor.DEFAULT_CURSOR));
        if (statusMessage != null) {
            showStatus(statusMessage, UiTheme.TEXT_MUTED);
        }
    }

    public void showStatus(String message, Color color) {
        lblStatus.setText(message);
        lblStatus.setForeground(color);
    }

    public void showWarningDialog(String title, String message) {
        JOptionPane.showMessageDialog(this, message, title, JOptionPane.WARNING_MESSAGE);
    }

    public void showErrorDialog(String title, String message) {
        JOptionPane.showMessageDialog(this, message, title, JOptionPane.ERROR_MESSAGE);
    }

    public boolean confirmDelete(String itemLabel, int id) {
        int choice = JOptionPane.showConfirmDialog(this,
                "Yakin menghapus data \"" + itemLabel + "\" (ID " + id + ")?",
                "Konfirmasi Hapus", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        return choice == JOptionPane.YES_OPTION;
    }

    // ===== Kontrak tampilan untuk subclass View =====

    protected abstract void buildForm(FormPanel form);

    protected abstract Object[] toRow(T item);

    public abstract void fillForm(T item);

    public abstract void clearForm();

    protected void buildToolbar(JPanel toolbar) {
        // Default: tanpa toolbar
    }

    protected int[] statusColumns() {
        return new int[0];
    }

    /** Hook agar subclass dapat mengatur minWidth & preferredWidth tiap kolom untuk scroll horizontal. */
    protected void configureTableColumnWidths(JTable table) {
        // Default: tidak ada penyesuaian khusus
    }

    protected static void setColumnWidth(JTable table, int columnIndex, int minWidth, int preferredWidth) {
        if (columnIndex < 0 || columnIndex >= table.getColumnModel().getColumnCount()) {
            return;
        }
        table.getColumnModel().getColumn(columnIndex).setMinWidth(minWidth);
        table.getColumnModel().getColumn(columnIndex).setPreferredWidth(preferredWidth);
    }

    // ===== Getter komponen UI =====

    public CrudButtonBar getButtonBar() {
        return buttonBar;
    }

    public JTable getTable() {
        return table;
    }
}
