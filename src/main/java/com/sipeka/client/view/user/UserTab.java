package com.sipeka.client.view.user;

import com.formdev.flatlaf.FlatClientProperties;
import com.sipeka.client.model.Role;
import com.sipeka.client.model.User;
import com.sipeka.client.util.UiTheme;
import com.sipeka.client.view.UserManagementPanel;
import com.sipeka.client.view.component.AbstractCrudTab;
import com.sipeka.client.view.component.FormPanel;
import com.sipeka.client.view.component.UiFactory;
import net.miginfocom.swing.MigLayout;

import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTable;
import javax.swing.JTextField;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.ComponentListener;
import java.util.List;

/**
 * View Tab "Data User" (MVC): hanya menyusun komponen UI dan menyediakan
 * method pembaruan tampilan serta getter input untuk {@link com.sipeka.client.controller.UserController}.
 */
public final class UserTab extends AbstractCrudTab<User> {
    private static final long serialVersionUID = 1L;

    public static final int MIN_PASSWORD_LENGTH = 6;
    private static final int COMPACT_MAX_WIDTH = 640;
    private static final int MEDIUM_MAX_WIDTH = 1024;
    private static final String[] COLUMNS = {"ID", "Username", "Nama Lengkap", "Email", "Role", "Status Akun"};
    private static final int COL_STATUS = 5;

    private FormPanel formPanel;
    private JPanel toolbarRef;
    private int currentBreakpoint = -1;
    private final JTextField txtUsername = UiFactory.createTextField("Username login");
    private final JPasswordField txtPassword = new JPasswordField();
    private final JTextField txtNamaLengkap = UiFactory.createTextField("Nama lengkap pengguna");
    private final JTextField txtEmail = UiFactory.createTextField("email@domain.com (opsional)");
    private final JComboBox<Role> cmbRole = new JComboBox<>();
    private final JCheckBox chkActive = new JCheckBox("Akun diizinkan login (Aktif)", true);
    private final JTextField txtCari = UiFactory.createTextField("Ketik username, nama lengkap, role, atau email...");
    private final JButton btnToggleActive = UiFactory.createSecondaryButton("Nonaktifkan Akun");
    private final JButton btnExportCsv = UiFactory.createSecondaryButton("Export CSV");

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
        getButtonBar().addExtraComponent(btnExportCsv);
        updatePasswordHint(true);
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
        form.addField("Username", txtUsername);
        form.addField("Password", txtPassword);
        form.addField("Nama Lengkap", txtNamaLengkap);
        form.addField("Email", txtEmail);
        form.addField("Role Pengguna", cmbRole);
        form.addField("Status Akun", chkActive);
    }

    @Override
    protected void buildToolbar(JPanel toolbar) {
        this.toolbarRef = toolbar;
        toolbar.setBackground(UiTheme.SURFACE_MUTED);
        toolbar.putClientProperty(FlatClientProperties.STYLE, "arc: 10; background: #161F33; border: 1,1,1,1,#1E293B,1,10");
        toolbar.setLayout(new MigLayout("fillx, insets 8 12 8 12, gapx 10", "[][320::,grow,fill]", "[34!]"));
        JLabel lblSearch = new JLabel("Pencarian User:");
        lblSearch.setFont(UiTheme.FONT_SMALL_BOLD);
        lblSearch.setForeground(UiTheme.TEXT_SUBTLE);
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
                mig.setRowConstraints("[34!][34!][]");
            } else {
                mig.setLayoutConstraints("fillx, insets 2 0 4 0, gapx 8, hidemode 3");
                mig.setColumnConstraints("[][][]push[][][]");
                mig.setRowConstraints("[34!]");
            }
            if (btnToggleActive.getParent() != null && btnToggleActive.getParent().getLayout() instanceof MigLayout extraMig) {
                if (breakpoint == 0) {
                    extraMig.setLayoutConstraints("wrap 1, fillx, insets 0, gapy 6");
                    extraMig.setColumnConstraints("[grow,fill]");
                    extraMig.setRowConstraints("[34!][34!]");
                } else {
                    extraMig.setLayoutConstraints("insets 0, gapx 8");
                    extraMig.setColumnConstraints("[][]");
                    extraMig.setRowConstraints("[34!]");
                }
                btnToggleActive.getParent().revalidate();
            }
            getButtonBar().revalidate();
            getButtonBar().repaint();
        }

        if (toolbarRef != null && toolbarRef.getLayout() instanceof MigLayout tbMig) {
            if (breakpoint == 0) {
                tbMig.setLayoutConstraints("wrap 1, fillx, insets 8 12 8 12, gapy 6");
                tbMig.setColumnConstraints("[grow,fill]");
                tbMig.setRowConstraints("[][34!]");
            } else {
                tbMig.setLayoutConstraints("fillx, insets 8 12 8 12, gapx 10");
                tbMig.setColumnConstraints("[][320::,grow,fill]");
                tbMig.setRowConstraints("[34!]");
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
    protected void configureTableColumnWidths(JTable table) {
        setColumnWidth(table, 0, 55, 65);
        setColumnWidth(table, 1, 130, 160);
        setColumnWidth(table, 2, 170, 220);
        setColumnWidth(table, 3, 180, 230);
        setColumnWidth(table, 4, 120, 150);
        setColumnWidth(table, 5, 120, 140);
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

    public JButton getBtnExportCsv() {
        return btnExportCsv;
    }
}
