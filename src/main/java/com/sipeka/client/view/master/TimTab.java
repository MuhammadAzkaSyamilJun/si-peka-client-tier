package com.sipeka.client.view.master;

import com.formdev.flatlaf.FlatClientProperties;
import com.sipeka.client.model.CabangGame;
import com.sipeka.client.model.PengaturanTurnamen;
import com.sipeka.client.model.Tim;
import com.sipeka.client.util.UiTheme;
import com.sipeka.client.view.UserManagementPanel;
import com.sipeka.client.view.component.AbstractCrudTab;
import com.sipeka.client.view.component.FormPanel;
import com.sipeka.client.view.component.PillLabel;
import com.sipeka.client.view.component.UiFactory;
import net.miginfocom.swing.MigLayout;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import java.math.BigDecimal;
import java.util.List;

/**
 * View Tab "Data Tim" (MVC): hanya menyusun komponen UI dan menyediakan
 * method pembaruan tampilan serta getter input untuk {@link com.sipeka.client.controller.TimController}.
 */
public final class TimTab extends AbstractCrudTab<Tim> {
    private static final long serialVersionUID = 1L;

    private static final int COMPACT_MAX_WIDTH = 640;
    private static final int MEDIUM_MAX_WIDTH = 1024;
    private static final String[] COLUMNS = {
            "ID", "Cabang", "Nama Tim", "Tag", "Kapten", "Kontak", "Status Bayar", "Kelayakan Tanding"
    };
    private static final int COL_STATUS_BAYAR = 6;
    private static final int COL_KELAYAKAN = 7;
    private static final CabangGame ALL_CABANG = new CabangGame(0, "Semua Cabang", "", 0, BigDecimal.ZERO);
    private static final PengaturanTurnamen ALL_TURNAMEN = new PengaturanTurnamen(
            0, 0, "", "Semua Turnamen", 0, 0, 0, 0, 0, 0, "", 0);

    private FormPanel formPanel;
    private JPanel toolbarRef;
    private int currentBreakpoint = -1;
    private final JComboBox<CabangGame> cmbCabang = new JComboBox<>();
    private final JTextField txtNamaTim = UiFactory.createTextField("Nama tim peserta");
    private final JTextField txtTag = UiFactory.createTextField("Tag tim, mis. PWV");
    private final JTextField txtKapten = UiFactory.createTextField("Nama kapten tim");
    private final JTextField txtKontak = UiFactory.createTextField("08xxxxxxxxxx");
    private final PillLabel lblStatusBayar = new PillLabel(Tim.STATUS_BELUM_LUNAS, SwingConstants.CENTER, 4, 12);
    private final PillLabel lblKelayakan = new PillLabel("BELUM LAYAK", SwingConstants.CENTER, 4, 12);
    private final JComboBox<CabangGame> cmbFilterCabang = new JComboBox<>();
    private final JComboBox<PengaturanTurnamen> cmbFilterTurnamen = new JComboBox<>();
    private final JTextField txtCari = UiFactory.createTextField("Cari nama tim, tag, atau kapten...");
    private final JButton btnExport = UiFactory.createSecondaryButton("Export ▾");
    private final JPopupMenu exportMenu = new JPopupMenu();
    private final JMenuItem itemExportPdf = new JMenuItem("Export Absensi (PDF)");
    private final JMenuItem itemExportCsv = new JMenuItem("Export Excel (CSV)");

    public TimTab() {
        super("Master Data Tim",
                "Pendaftaran tim baru dimulai dengan status BELUM_LUNAS dan berubah otomatis saat pembayaran divalidasi.",
                COLUMNS);
        initializeUI();
    }

    @Override
    protected void initializeUI() {
        super.initializeUI();
        exportMenu.add(itemExportPdf);
        exportMenu.add(itemExportCsv);
        btnExport.addActionListener(e -> exportMenu.show(btnExport, 0, btnExport.getHeight()));
        getButtonBar().addExtraComponent(btnExport);
        UserManagementPanel.applyDarkCrudTab(this, statusColumns());
    }

    @Override
    protected FormPanel createFormPanel() {
        this.formPanel = new FormPanel(3);
        return this.formPanel;
    }

    @Override
    protected void buildForm(FormPanel form) {
        form.addField("Cabang Game", cmbCabang);
        form.addField("Nama Tim", txtNamaTim);
        form.addField("Tag / Singkatan Tim", txtTag);
        form.addField("Nama Kapten", txtKapten);
        form.addField("Kontak WhatsApp / HP", txtKontak);

        JPanel statusBadges = new JPanel(new MigLayout("insets 0, gapx 8", "[][]", "[center]"));
        statusBadges.setOpaque(false);
        statusBadges.add(lblStatusBayar);
        statusBadges.add(lblKelayakan);
        form.addField("Status Pembayaran & Kelayakan", statusBadges);

        showReadOnlyStatus(Tim.STATUS_BELUM_LUNAS, false);
    }

    @Override
    protected void buildToolbar(JPanel toolbar) {
        this.toolbarRef = toolbar;
        toolbar.setLayout(new MigLayout("wrap 4, fillx, insets 8 12 8 12, gapx 10, gapy 8", "[][grow,fill]14[][grow,fill]", "[34!][34!]"));
        txtCari.putClientProperty(FlatClientProperties.TEXT_FIELD_SHOW_CLEAR_BUTTON, true);

        JLabel lblFilter = new JLabel("Filter Cabang:");
        lblFilter.setFont(UiTheme.FONT_SMALL_BOLD);
        lblFilter.setForeground(UiTheme.TEXT_SUBTLE);

        JLabel lblTurnamen = new JLabel("Filter Turnamen:");
        lblTurnamen.setFont(UiTheme.FONT_SMALL_BOLD);
        lblTurnamen.setForeground(UiTheme.TEXT_SUBTLE);

        JLabel lblSearch = new JLabel("Cari Tim:");
        lblSearch.setFont(UiTheme.FONT_SMALL_BOLD);
        lblSearch.setForeground(UiTheme.TEXT_SUBTLE);

        toolbar.add(lblFilter);
        toolbar.add(cmbFilterCabang);
        toolbar.add(lblTurnamen);
        toolbar.add(cmbFilterTurnamen);
        toolbar.add(lblSearch);
        toolbar.add(txtCari, "spanx, growx");
    }

    @Override
    protected void updateResponsiveColumns() {
        int width = getWidth();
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
        if (btnExport.getParent() != null && btnExport.getParent().getLayout() instanceof MigLayout extraMig) {
            if (breakpoint == 0) {
                extraMig.setLayoutConstraints("fillx, insets 0");
                extraMig.setColumnConstraints("[grow,fill]");
            } else {
                extraMig.setLayoutConstraints("insets 0, gapx 8");
                extraMig.setColumnConstraints("[]");
            }
            extraMig.setRowConstraints("[34!]");
            btnExport.getParent().revalidate();
        }

        if (toolbarRef != null && toolbarRef.getLayout() instanceof MigLayout tbMig) {
            if (breakpoint == 0) {
                tbMig.setLayoutConstraints("wrap 1, fillx, insets 8 12 8 12, gapy 6");
                tbMig.setColumnConstraints("[grow,fill]");
                tbMig.setRowConstraints("[][34!][][34!][][34!]");
            } else {
                tbMig.setLayoutConstraints("wrap 4, fillx, insets 8 12 8 12, gapx 10, gapy 8");
                tbMig.setColumnConstraints("[][grow,fill]14[][grow,fill]");
                tbMig.setRowConstraints("[34!][34!]");
            }
            toolbarRef.revalidate();
            toolbarRef.repaint();
        }

        updateTableResizeMode();
        revalidate();
        repaint();
    }

    @Override
    protected int[] statusColumns() {
        return new int[]{COL_STATUS_BAYAR, COL_KELAYAKAN};
    }

    @Override
    protected void configureTableColumnWidths(JTable table) {
        setColumnWidth(table, 0, 55, 65);
        setColumnWidth(table, 1, 85, 100);
        setColumnWidth(table, 2, 170, 220);
        setColumnWidth(table, 3, 75, 90);
        setColumnWidth(table, 4, 140, 175);
        setColumnWidth(table, 5, 125, 145);
        setColumnWidth(table, 6, 125, 145);
        setColumnWidth(table, 7, 135, 160);
    }

    @Override
    protected Object[] toRow(Tim tim) {
        return new Object[]{
                tim.getId(),
                tim.getNamaCabang(),
                tim.getNamaTim(),
                tim.getTag(),
                tim.getNamaKapten(),
                tim.getKontak(),
                tim.getStatusBayar(),
                kelayakanLabel(tim.isLayakTanding())
        };
    }

    @Override
    public void fillForm(Tim tim) {
        UiFactory.selectById(cmbCabang, tim.getIdCabang());
        txtNamaTim.setText(tim.getNamaTim() != null ? tim.getNamaTim() : "");
        txtTag.setText(tim.getTag() != null ? tim.getTag() : "");
        txtKapten.setText(tim.getNamaKapten() != null ? tim.getNamaKapten() : "");
        txtKontak.setText(tim.getKontak() != null ? tim.getKontak() : "");
        showReadOnlyStatus(tim.getStatusBayar(), tim.isLayakTanding());
    }

    @Override
    public void clearForm() {
        if (cmbCabang.getItemCount() > 0) {
            cmbCabang.setSelectedIndex(0);
        }
        txtNamaTim.setText("");
        txtTag.setText("");
        txtKapten.setText("");
        txtKontak.setText("");
        showReadOnlyStatus(Tim.STATUS_BELUM_LUNAS, false);
        txtNamaTim.requestFocusInWindow();
    }

    // ===== Method pembaruan komponen UI (dipanggil Controller) =====

    public void setCabangOptions(List<CabangGame> cabangList) {
        CabangGame formSelection = getSelectedCabang();
        CabangGame filterSelection = getSelectedFilterCabang();

        cmbCabang.removeAllItems();
        cmbFilterCabang.removeAllItems();
        cmbFilterCabang.addItem(ALL_CABANG);
        for (CabangGame cabang : cabangList) {
            cmbCabang.addItem(cabang);
            cmbFilterCabang.addItem(cabang);
        }
        if (formSelection != null) {
            UiFactory.selectById(cmbCabang, formSelection.getId());
        }
        if (filterSelection != null) {
            UiFactory.selectById(cmbFilterCabang, filterSelection.getId());
        }
    }

    public void setTurnamenOptions(List<PengaturanTurnamen> turnamenList) {
        PengaturanTurnamen previous = getSelectedFilterTurnamen();
        cmbFilterTurnamen.removeAllItems();
        cmbFilterTurnamen.addItem(ALL_TURNAMEN);
        for (PengaturanTurnamen item : turnamenList) {
            cmbFilterTurnamen.addItem(item);
        }
        if (previous != null) {
            UiFactory.selectById(cmbFilterTurnamen, previous.getId());
        }
    }

   public void showReadOnlyStatus(String statusBayar, boolean layak) {
        String safeStatus = statusBayar != null ? statusBayar : Tim.STATUS_BELUM_LUNAS;
        boolean lunas = Tim.STATUS_LUNAS.equalsIgnoreCase(safeStatus);
        if (lunas) {
            lblStatusBayar.configure(safeStatus,
                    UiTheme.DARK_STATUS_OK_FG, UiTheme.DARK_STATUS_OK_BG, UiTheme.DARK_STATUS_OK_BORDER);
        } else {
            lblStatusBayar.configure(safeStatus,
                    UiTheme.DARK_STATUS_BAD_FG, UiTheme.DARK_STATUS_BAD_BG, UiTheme.DARK_STATUS_BAD_BORDER);
        }
        if (layak) {
            lblKelayakan.configure(kelayakanLabel(true),
                    UiTheme.DARK_STATUS_OK_FG, UiTheme.DARK_STATUS_OK_BG, UiTheme.DARK_STATUS_OK_BORDER);
        } else {
            lblKelayakan.configure(kelayakanLabel(false),
                    UiTheme.DARK_STATUS_BAD_FG, UiTheme.DARK_STATUS_BAD_BG, UiTheme.DARK_STATUS_BAD_BORDER);
        }
    }

    private static String kelayakanLabel(boolean layak) {
        return layak ? "LAYAK TANDING" : "BELUM LAYAK";
    }

    // ===== Getter input & komponen form =====

    public JComboBox<CabangGame> getCmbCabang() {
        return cmbCabang;
    }

    public CabangGame getSelectedCabang() {
        int index = cmbCabang.getSelectedIndex();
        return index >= 0 ? cmbCabang.getItemAt(index) : null;
    }

    public JTextField getTxtNamaTim() {
        return txtNamaTim;
    }

    public String getNamaTimInput() {
        return txtNamaTim.getText();
    }

    public JTextField getTxtTag() {
        return txtTag;
    }

    public String getTagInput() {
        return txtTag.getText();
    }

    public JTextField getTxtKapten() {
        return txtKapten;
    }

    public String getKaptenInput() {
        return txtKapten.getText();
    }

    public JTextField getTxtKontak() {
        return txtKontak;
    }

    public String getKontakInput() {
        return txtKontak.getText();
    }

    public JComboBox<CabangGame> getCmbFilterCabang() {
        return cmbFilterCabang;
    }

    public CabangGame getSelectedFilterCabang() {
        int index = cmbFilterCabang.getSelectedIndex();
        return index >= 0 ? cmbFilterCabang.getItemAt(index) : null;
    }

    public JComboBox<PengaturanTurnamen> getCmbFilterTurnamen() {
        return cmbFilterTurnamen;
    }

    public PengaturanTurnamen getSelectedFilterTurnamen() {
        int index = cmbFilterTurnamen.getSelectedIndex();
        return index >= 0 ? cmbFilterTurnamen.getItemAt(index) : null;
    }

    public JTextField getTxtCari() {
        return txtCari;
    }

    public String getSearchKeyword() {
        return txtCari.getText().trim();
    }

    public JButton getBtnExport() {
        return btnExport;
    }

    public JMenuItem getItemExportPdf() {
        return itemExportPdf;
    }

    public JMenuItem getItemExportCsv() {
        return itemExportCsv;
    }
}
