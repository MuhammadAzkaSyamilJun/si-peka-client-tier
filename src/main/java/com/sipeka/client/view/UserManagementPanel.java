package com.sipeka.client.view;

import com.formdev.flatlaf.FlatClientProperties;
import com.sipeka.client.controller.RoleController;
import com.sipeka.client.controller.UserController;
import com.sipeka.client.view.user.RoleTab;
import com.sipeka.client.view.user.UserTab;
import net.miginfocom.swing.MigLayout;

import javax.swing.JPanel;
import javax.swing.JTabbedPane;

/**
 * Modul 1 — Manajemen User (PIC: Nana Irawan).
 * Menyusun tab View dengan gaya underline modern FlatLaf dan menghubungkannya
 * ke masing-masing Controller MVC ({@link RoleController}, {@link UserController}).
 */
public class UserManagementPanel extends JPanel {
    private static final long serialVersionUID = 1L;

    private final JTabbedPane tabs = new JTabbedPane();
    private final RoleTab roleTab = new RoleTab();
    private final UserTab userTab = new UserTab();
    private final transient RoleController roleController;
    private final transient UserController userController;

    public UserManagementPanel() {
        initializeUI();
        this.roleController = new RoleController(roleTab);
        this.userController = new UserController(userTab);
        setupEventHandlers();
        loadInitialData();
    }

    private void initializeUI() {
        setLayout(new MigLayout("fill, insets 16 24 20 24", "[grow,fill]", "[grow,fill]"));
        setOpaque(false);
        tabs.putClientProperty(FlatClientProperties.TABBED_PANE_TAB_TYPE,
                FlatClientProperties.TABBED_PANE_TAB_TYPE_UNDERLINED);
        tabs.putClientProperty(FlatClientProperties.STYLE, "tabHeight: 40; tabSelectionHeight: 3");
        tabs.addTab("Role & Hak Akses", roleTab);
        tabs.addTab("Data User", userTab);
        add(tabs);
    }

    private void setupEventHandlers() {
        tabs.addChangeListener(e -> onTabChanged());
    }

    private void loadInitialData() {
        tabs.setSelectedComponent(roleTab);
    }

    private void onTabChanged() {
        if (tabs.getSelectedComponent() == userTab) {
            userController.refreshRoles();
        }
    }

    /** Memuat ulang data role dan user (mis. saat menerima event WebSocket realtime). */
    public void refreshAll() {
        roleController.reload("Sinkronisasi realtime");
        userController.reload("Sinkronisasi realtime");
        userController.refreshRoles();
    }

    // ===== Getter =====

    public RoleTab getRoleTab() {
        return roleTab;
    }

    public UserTab getUserTab() {
        return userTab;
    }

    public RoleController getRoleController() {
        return roleController;
    }

    public UserController getUserController() {
        return userController;
    }
}
