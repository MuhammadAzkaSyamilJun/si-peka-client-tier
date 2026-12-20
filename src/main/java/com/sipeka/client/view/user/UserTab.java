package com.sipeka.client.view.user;

import com.formdev.flatlaf.FlatClientProperties;
import com.sipeka.client.model.Role;
import com.sipeka.client.model.User;
import com.sipeka.client.util.UiTheme;
import com.sipeka.client.view.component.AbstractCrudTab;
import com.sipeka.client.view.component.FormPanel;
import com.sipeka.client.view.component.UiFactory;

import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.util.List;

/**
 * View Tab "Data User" (MVC): hanya menyusun komponen UI dan menyediakan
 * method pembaruan tampilan serta getter input untuk {@link com.sipeka.client.controller.UserController}.
 */
public final class UserTab extends AbstractCrudTab<User> {
    private static final long serialVersionUID = 1L;

    public static final int MIN_PASSWORD_LENGTH = 6;
    private static final String[] COLUMNS = {"ID", "Username", "Nama Lengkap", "Email", "Role", "Status Akun"};
    private static final int COL_STATUS = 5;

    private final JTextField txtUsername = UiFactory.createTextField("Username login");
    private final JPasswordField txtPassword = new JPasswordField();
    private final JTextField txtNamaLengkap = UiFactory.createTextField("Nama lengkap pengguna");
    private final JTextField txtEmail = UiFactory.createTextField("email@domain.com (opsional)");
    private final JComboBox<Role> cmbRole = new JComboBox<>();
    private final JCheckBox chkActive = new JCheckBox("Akun diizinkan login (Aktif)", true);
    private final JTextField txtCari = UiFactory.createTextField("Ketik username, nama lengkap, role, atau email...");
    private final JButton btnToggleActive = UiFactory.createSecondaryButton("Nonaktifkan Akun");

    public UserTab() {
        super("Manajemen Data User",
                "Kelola akun panitia, bendahara, operator, dan peserta beserta pencarian asynchronous.",
                COLUMNS);
        initializeUI();
    }

    @Override
    protected void initializeUI() {
        super.initializeUI();
        txtPassword.putClientProperty(FlatClientProperties.STYLE, "showRevealButton: true");
        txtCari.putClientProperty(FlatClientProperties.TEXT_FIELD_SHOW_CLEAR_BUTTON, true);
        btnToggleActive.setEnabled(false);
        getButtonBar().addExtraComponent(btnToggleActive);
        updatePasswordHint(true);
    }

    @Override
    protected void buildForm(FormPanel form) {
        form.addField("Username", txtUsername);
        form.addField("Password", txtPassword);
        form.addField("Nama Lengkap", txtNamaLengkap);
        form.addField("Email", txtEmail);
        form.addField("Role Pengguna", cmbRole);
        form.addField("Status Akun", chkActive);
    }

    @Override
    protected void buildToolbar(JPanel toolbar) {
        JLabel lblSearch = new JLabel("Pencarian User:");
        lblSearch.setFont(UiTheme.FONT_SMALL_BOLD);
        lblSearch.setForeground(UiTheme.TEXT_SUBTLE);
        toolbar.add(lblSearch);
        toolbar.add(txtCari, "w 320::, h 34!, growx");
    }

    @Override
    protected int[] statusColumns() {
        return new int[]{COL_STATUS};
    }

    @Override
    protected Object[] toRow(User user) {
        String email = user.getEmail();
        return new Object[]{
                user.getId(),
                user.getUsername(),
                user.getNamaLengkap(),
                email == null || email.isBlank() ? "-" : email,
                user.getNamaRole(),
                user.isActiveAccount() ? "AKTIF" : "NONAKTIF"
        };
    }

    @Override
    public void fillForm(User user) {
        txtUsername.setText(user.getUsername() != null ? user.getUsername() : "");
        txtPassword.setText("");
        txtNamaLengkap.setText(user.getNamaLengkap() != null ? user.getNamaLengkap() : "");
        txtEmail.setText(user.getEmail() != null ? user.getEmail() : "");
        UiFactory.selectById(cmbRole, user.getIdRole());
        chkActive.setSelected(user.isActiveAccount());
        updatePasswordHint(false);
    }

    @Override
    public void clearForm() {
        txtUsername.setText("");
        txtPassword.setText("");
        txtNamaLengkap.setText("");
        txtEmail.setText("");
        if (cmbRole.getItemCount() > 0) {
            cmbRole.setSelectedIndex(0);
        }
        chkActive.setSelected(true);
        updatePasswordHint(true);
        txtUsername.requestFocusInWindow();
    }

    // ===== Method pembaruan komponen UI (dipanggil Controller) =====

    public void setRoleOptions(List<Role> roles) {
        Role previous = getSelectedRole();
        cmbRole.removeAllItems();
        roles.forEach(cmbRole::addItem);
        if (previous != null) {
            UiFactory.selectById(cmbRole, previous.getId());
        }
    }

    public void setToggleButtonState(boolean enabled, boolean currentlyActive) {
        btnToggleActive.setEnabled(enabled);
        btnToggleActive.setText(enabled && !currentlyActive ? "Aktifkan Akun" : "Nonaktifkan Akun");
    }

    public void updatePasswordHint(boolean newAccount) {
        txtPassword.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT,
                newAccount ? "Min. " + MIN_PASSWORD_LENGTH + " karakter" : "Kosongkan jika tidak diubah");
        txtPassword.repaint();
    }

    // ===== Getter input & komponen form =====

    public JTextField getTxtUsername() {
        return txtUsername;
    }

    public String getUsernameInput() {
        return txtUsername.getText();
    }

    public JPasswordField getTxtPassword() {
        return txtPassword;
    }

    public char[] getPasswordInput() {
        return txtPassword.getPassword();
    }

    public JTextField getTxtNamaLengkap() {
        return txtNamaLengkap;
    }

    public String getNamaLengkapInput() {
        return txtNamaLengkap.getText();
    }

    public JTextField getTxtEmail() {
        return txtEmail;
    }

    public String getEmailInput() {
        return txtEmail.getText();
    }

    public JComboBox<Role> getCmbRole() {
        return cmbRole;
    }

    public Role getSelectedRole() {
        int index = cmbRole.getSelectedIndex();
        return index >= 0 ? cmbRole.getItemAt(index) : null;
    }

    public boolean isActiveSelected() {
        return chkActive.isSelected();
    }

    public JTextField getTxtCari() {
        return txtCari;
    }

    public String getSearchKeyword() {
        return txtCari.getText().trim();
    }

    public JButton getBtnToggleActive() {
        return btnToggleActive;
    }
}
