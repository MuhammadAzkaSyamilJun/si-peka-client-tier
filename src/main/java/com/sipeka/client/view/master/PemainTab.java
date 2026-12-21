package com.sipeka.client.view.master;

import com.formdev.flatlaf.FlatClientProperties;
import com.sipeka.client.model.Pemain;
import com.sipeka.client.model.PengaturanTurnamen;
import com.sipeka.client.model.Tim;
import com.sipeka.client.util.UiTheme;
import com.sipeka.client.view.UserManagementPanel;
import com.sipeka.client.view.component.AbstractCrudTab;
import com.sipeka.client.view.component.FormPanel;
import com.sipeka.client.view.component.UiFactory;
import net.miginfocom.swing.MigLayout;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JTextField;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.ComponentListener;
import java.util.List;
import java.util.Objects;

/**
 * View Tab "Data Pemain (Roster)" (MVC): hanya menyusun komponen UI dan menyediakan
 * method pembaruan tampilan serta getter input untuk {@link com.sipeka.client.controller.PemainController}.
 */
public final class PemainTab extends AbstractCrudTab<Pemain> {
    private static final long serialVersionUID = 1L;

    private static final int COMPACT_MAX_WIDTH = 640;
    private static final int MEDIUM_MAX_WIDTH = 1024;
    private static final String[] COLUMNS = {"ID", "Tim", "Nickname", "Nama Lengkap", "Role In-Game", "Status Roster"};
    private static final int COL_STATUS = 5;
    private static final String[] ROLE_SUGGESTIONS = {
            "Jungler", "Gold Laner", "EXP Laner", "Mid Laner", "Roamer",
            "Duelist", "Controller", "Initiator", "Sentinel", "Flex"
    };
    private static final PengaturanTurnamen ALL_TURNAMEN = new PengaturanTurnamen(
            0, 0, "", "Semua Turnamen", 0, 0, 0, 0, 0, 0, "", 0);
    private static final Tim NO_TIM_FOUND = new Tim(
            0, 0, "", "Tim tidak ditemukan", "", "", "", "", Boolean.FALSE);

    private FormPanel formPanel;
    private JPanel toolbarRef;
    private int currentBreakpoint = -1;
    private final JTextField txtCariTim = UiFactory.createTextField("Cari tim (nama, tag, atau kapten)...");
    private final JComboBox<Tim> cmbTim = new JComboBox<>();
    private final JTextField txtNickname = UiFactory.createTextField("Nickname in-game, mis. PWV.Kairi");
    private final JTextField txtNamaLengkap = UiFactory.createTextField("Nama lengkap pemain");
    private final JComboBox<String> cmbRoleIngame = new JComboBox<>(ROLE_SUGGESTIONS);
    private final JComboBox<String> cmbStatus = new JComboBox<>(new String[]{Pemain.STATUS_INTI, Pemain.STATUS_CADANGAN});
    private final JComboBox<PengaturanTurnamen> cmbFilterTurnamen = new JComboBox<>();
    private final JTextField txtCari = UiFactory.createTextField("Cari nickname, nama lengkap, atau role...");
    private final JButton btnExport = UiFactory.createSecondaryButton("Export ▾");
    private final JPopupMenu exportMenu = new JPopupMenu();
    private final JMenuItem itemExportPdf = new JMenuItem("Export Absensi (PDF)");
    private final JMenuItem itemExportCsv = new JMenuItem("Export Excel (CSV)");

    public PemainTab() {
        super("Master Data Pemain (Roster)",
                "Daftarkan susunan pemain inti dan cadangan per tim beserta role in-game masing-masing.",
                COLUMNS);
        initializeUI();
    }

    @Override
    protected void initializeUI() {
        super.initializeUI();
        cmbRoleIngame.setEditable(true);
        exportMenu.add(itemExportPdf);
        exportMenu.add(itemExportCsv);
        btnExport.addActionListener(e -> exportMenu.show(btnExport, 0, btnExport.getHeight()));
        getButtonBar().addExtraComponent(btnExport);
        UserManagementPanel.applyDarkCrudTab(this, statusColumns());
        for (ComponentListener listener : getComponentListeners()) {
            removeComponentListener(listener);
        }
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                applyResponsiveLayout(getWidth());
            }
        });
    }

    @Override
    protected FormPanel createFormPanel() {
        this.formPanel = new FormPanel(3);
        return this.formPanel;
    }

    @Override
    protected void buildForm(FormPanel form) {
        txtCariTim.putClientProperty(FlatClientProperties.TEXT_FIELD_SHOW_CLEAR_BUTTON, true);
        JPanel timPicker = new JPanel(new MigLayout("wrap 1, fillx, insets 0, gapy 4", "[grow,fill]"));
        timPicker.setOpaque(false);
        timPicker.add(txtCariTim);
        timPicker.add(cmbTim);
        form.addField("Tim Peserta", timPicker);
        form.addField("Nickname In-Game", txtNickname);
        form.addField("Nama Lengkap Pemain", txtNamaLengkap);
        form.addField("Role In-Game", cmbRoleIngame);
        form.addField("Status Roster", cmbStatus);
    }

    @Override
    protected void buildToolbar(JPanel toolbar) {
        this.toolbarRef = toolbar;
        toolbar.setLayout(new MigLayout("fillx, insets 8 12 8 12, gapx 10", "[][240!]18[][240::,grow,fill]", "[34!]"));
        txtCari.putClientProperty(FlatClientProperties.TEXT_FIELD_SHOW_CLEAR_BUTTON, true);

        JLabel lblFilter = new JLabel("Filter Turnamen:");
        lblFilter.setFont(UiTheme.FONT_SMALL_BOLD);
        lblFilter.setForeground(UiTheme.TEXT_SUBTLE);

        JLabel lblSearch = new JLabel("Cari Pemain:");
        lblSearch.setFont(UiTheme.FONT_SMALL_BOLD);
        lblSearch.setForeground(UiTheme.TEXT_SUBTLE);

        toolbar.add(lblFilter);
        toolbar.add(cmbFilterTurnamen);
        toolbar.add(lblSearch);
        toolbar.add(txtCari);
    }

    private void applyResponsiveLayout(int width) {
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
            switch (breakpoint) {
                case 0 -> {
                    tbMig.setLayoutConstraints("wrap 1, fillx, insets 8 12 8 12, gapy 6");
                    tbMig.setColumnConstraints("[grow,fill]");
                    tbMig.setRowConstraints("[][34!][][34!]");
                }
                case 1 -> {
                    tbMig.setLayoutConstraints("wrap 2, fillx, insets 8 12 8 12, gapx 10, gapy 8");
                    tbMig.setColumnConstraints("[][grow,fill]");
                    tbMig.setRowConstraints("[34!][34!]");
                }
                default -> {
                    tbMig.setLayoutConstraints("fillx, insets 8 12 8 12, gapx 10");
                    tbMig.setColumnConstraints("[][240!]18[][240::,grow,fill]");
                    tbMig.setRowConstraints("[34!]");
                }
            }
            toolbarRef.revalidate();
            toolbarRef.repaint();
        }

        revalidate();
        repaint();
    }

    @Override
    protected int[] statusColumns() {
        return new int[]{COL_STATUS};
    }

    @Override
    protected Object[] toRow(Pemain pemain) {
        return new Object[]{
                pemain.getId(),
                pemain.getNamaTim(),
                pemain.getNickname(),
                pemain.getNamaLengkap(),
                pemain.getRoleIngame(),
                pemain.getStatusPemain()
        };
    }

    @Override
    public void fillForm(Pemain pemain) {
        UiFactory.selectById(cmbTim, pemain.getIdTim());
        txtNickname.setText(pemain.getNickname() != null ? pemain.getNickname() : "");
        txtNamaLengkap.setText(pemain.getNamaLengkap() != null ? pemain.getNamaLengkap() : "");
        cmbRoleIngame.setSelectedItem(pemain.getRoleIngame() != null ? pemain.getRoleIngame() : "");
        cmbStatus.setSelectedItem(pemain.getStatusPemain());
    }

    @Override
    public void clearForm() {
        txtCariTim.setText("");
        if (cmbTim.getItemCount() > 0) {
            cmbTim.setSelectedIndex(0);
        }
        txtNickname.setText("");
        txtNamaLengkap.setText("");
        cmbRoleIngame.setSelectedIndex(0);
        cmbStatus.setSelectedItem(Pemain.STATUS_INTI);
        txtNickname.requestFocusInWindow();
    }

    // ===== Method pembaruan komponen UI (dipanggil Controller) =====

    public void setTimOptions(List<Tim> timList) {
        Tim formSelection = getSelectedTim();

        cmbTim.removeAllItems();
        if (timList == null || timList.isEmpty()) {
            cmbTim.addItem(NO_TIM_FOUND);
            return;
        }
        for (Tim tim : timList) {
            cmbTim.addItem(tim);
        }
        if (formSelection != null && formSelection.getId() > 0) {
            UiFactory.selectById(cmbTim, formSelection.getId());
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

    // ===== Getter input & komponen form =====

    public JTextField getTxtCariTim() {
        return txtCariTim;
    }

    public String getTimSearchKeyword() {
        return txtCariTim.getText().trim();
    }

    public JComboBox<Tim> getCmbTim() {
        return cmbTim;
    }

    public Tim getSelectedTim() {
        int index = cmbTim.getSelectedIndex();
        return index >= 0 ? cmbTim.getItemAt(index) : null;
    }

    public JTextField getTxtNickname() {
        return txtNickname;
    }

    public String getNicknameInput() {
        return txtNickname.getText();
    }

    public JTextField getTxtNamaLengkap() {
        return txtNamaLengkap;
    }

    public String getNamaLengkapInput() {
        return txtNamaLengkap.getText();
    }

    public JComboBox<String> getCmbRoleIngame() {
        return cmbRoleIngame;
    }

    public String getRoleIngameInput() {
        Object value = cmbRoleIngame.isEditable()
                ? cmbRoleIngame.getEditor().getItem()
                : cmbRoleIngame.getSelectedItem();
        return Objects.toString(value, "");
    }

    public JComboBox<String> getCmbStatus() {
        return cmbStatus;
    }

    public String getSelectedStatus() {
        int index = cmbStatus.getSelectedIndex();
        return index >= 0 ? cmbStatus.getItemAt(index) : null;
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
