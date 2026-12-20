package com.sipeka.client.view.master;

import com.formdev.flatlaf.FlatClientProperties;
import com.sipeka.client.model.Pemain;
import com.sipeka.client.model.Tim;
import com.sipeka.client.util.UiTheme;
import com.sipeka.client.view.component.AbstractCrudTab;
import com.sipeka.client.view.component.FormPanel;
import com.sipeka.client.view.component.UiFactory;

import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import java.util.List;
import java.util.Objects;

/**
 * View Tab "Data Pemain (Roster)" (MVC): hanya menyusun komponen UI dan menyediakan
 * method pembaruan tampilan serta getter input untuk {@link com.sipeka.client.controller.PemainController}.
 */
public final class PemainTab extends AbstractCrudTab<Pemain> {
    private static final long serialVersionUID = 1L;

    private static final String[] COLUMNS = {"ID", "Tim", "Nickname", "Nama Lengkap", "Role In-Game", "Status Roster"};
    private static final int COL_STATUS = 5;
    private static final String[] ROLE_SUGGESTIONS = {
            "Jungler", "Gold Laner", "EXP Laner", "Mid Laner", "Roamer",
            "Duelist", "Controller", "Initiator", "Sentinel", "Flex"
    };
    private static final Tim ALL_TIM = new Tim(0, 0, null, "Semua Tim", null, null, null, null, null);

    private final JComboBox<Tim> cmbTim = new JComboBox<>();
    private final JTextField txtNickname = UiFactory.createTextField("Nickname in-game, mis. PWV.Kairi");
    private final JTextField txtNamaLengkap = UiFactory.createTextField("Nama lengkap pemain");
    private final JComboBox<String> cmbRoleIngame = new JComboBox<>(ROLE_SUGGESTIONS);
    private final JComboBox<String> cmbStatus = new JComboBox<>(new String[]{Pemain.STATUS_INTI, Pemain.STATUS_CADANGAN});
    private final JComboBox<Tim> cmbFilterTim = new JComboBox<>();
    private final JTextField txtCari = UiFactory.createTextField("Cari nickname, nama lengkap, atau role...");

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
    }

    @Override
    protected void buildForm(FormPanel form) {
        form.addField("Tim Peserta", cmbTim);
        form.addField("Nickname In-Game", txtNickname);
        form.addField("Nama Lengkap Pemain", txtNamaLengkap);
        form.addField("Role In-Game", cmbRoleIngame);
        form.addField("Status Roster", cmbStatus);
    }

    @Override
    protected void buildToolbar(JPanel toolbar) {
        txtCari.putClientProperty(FlatClientProperties.TEXT_FIELD_SHOW_CLEAR_BUTTON, true);

        JLabel lblFilter = new JLabel("Filter Tim:");
        lblFilter.setFont(UiTheme.FONT_SMALL_BOLD);
        lblFilter.setForeground(UiTheme.TEXT_SUBTLE);

        JLabel lblSearch = new JLabel("Cari Pemain:");
        lblSearch.setFont(UiTheme.FONT_SMALL_BOLD);
        lblSearch.setForeground(UiTheme.TEXT_SUBTLE);

        toolbar.add(lblFilter);
        toolbar.add(cmbFilterTim, "w 220!, h 34!");
        toolbar.add(lblSearch, "gapleft 8");
        toolbar.add(txtCari, "w 240::, h 34!, growx");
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
        Tim filterSelection = getSelectedFilterTim();

        cmbTim.removeAllItems();
        cmbFilterTim.removeAllItems();
        cmbFilterTim.addItem(ALL_TIM);
        for (Tim tim : timList) {
            cmbTim.addItem(tim);
            cmbFilterTim.addItem(tim);
        }
        if (formSelection != null) {
            UiFactory.selectById(cmbTim, formSelection.getId());
        }
        if (filterSelection != null) {
            UiFactory.selectById(cmbFilterTim, filterSelection.getId());
        }
    }

    // ===== Getter input & komponen form =====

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

    public JComboBox<Tim> getCmbFilterTim() {
        return cmbFilterTim;
    }

    public Tim getSelectedFilterTim() {
        int index = cmbFilterTim.getSelectedIndex();
        return index >= 0 ? cmbFilterTim.getItemAt(index) : null;
    }

    public JTextField getTxtCari() {
        return txtCari;
    }

    public String getSearchKeyword() {
        return txtCari.getText().trim();
    }
}
