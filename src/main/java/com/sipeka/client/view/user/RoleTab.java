package com.sipeka.client.view.user;

import com.sipeka.client.model.Role;
import com.sipeka.client.view.UserManagementPanel;
import com.sipeka.client.view.component.AbstractCrudTab;
import com.sipeka.client.view.component.FormPanel;
import com.sipeka.client.view.component.UiFactory;
import net.miginfocom.swing.MigLayout;

import javax.swing.JCheckBox;
import javax.swing.JTable;
import javax.swing.JTextField;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.ComponentListener;

/**
 * View Tab "Role & Hak Akses" (MVC): hanya menyusun komponen UI dan menyediakan
 * method pengisian tabel/form serta getter input untuk {@link com.sipeka.client.controller.RoleController}.
 */
public final class RoleTab extends AbstractCrudTab<Role> {
    private static final long serialVersionUID = 1L;

    private static final int COMPACT_MAX_WIDTH = 640;
    private static final int MEDIUM_MAX_WIDTH = 1024;
    private static final String[] COLUMNS = {"ID", "Nama Role", "Akses Kas Internal", "Deskripsi"};
    private static final int COL_AKSES_KAS = 2;

    private FormPanel formPanel;
    private int currentBreakpoint = -1;
    private final JTextField txtNamaRole = UiFactory.createTextField("Contoh: Bendahara");
    private final JCheckBox chkAksesKas = new JCheckBox("Izinkan akses ke menu Transaksi & Kas");
    private final JTextField txtDeskripsi = UiFactory.createTextField("Keterangan singkat wewenang peran (opsional)");

    public RoleTab() {
        super("Manajemen Role & Hak Akses",
                "Atur peran pengguna sistem beserta izin akses ke modul Transaksi & Kas internal panitia.",
                COLUMNS);
        initializeUI();
    }

    @Override
    protected void initializeUI() {
        super.initializeUI();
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
        revalidate();
        repaint();
    }

    @Override
    protected void buildForm(FormPanel form) {
        form.addField("Nama Role", txtNamaRole);
        form.addField("Hak Akses Kas", chkAksesKas);
        form.addFullWidth("Deskripsi Peran", txtDeskripsi);
    }

    @Override
    protected int[] statusColumns() {
        return new int[]{COL_AKSES_KAS};
    }

    @Override
    protected void configureTableColumnWidths(JTable table) {
        setColumnWidth(table, 0, 55, 65);
        setColumnWidth(table, 1, 150, 190);
        setColumnWidth(table, 2, 140, 170);
        setColumnWidth(table, 3, 260, 380);
    }

    @Override
    protected Object[] toRow(Role role) {
        String deskripsi = role.getDeskripsi();
        return new Object[]{
                role.getId(),
                role.getNamaRole(),
                role.isAksesKas() ? "TRUE (Diizinkan)" : "FALSE (Ditolak)",
                deskripsi == null || deskripsi.isBlank() ? "-" : deskripsi
        };
    }

    @Override
    public void fillForm(Role role) {
        txtNamaRole.setText(role.getNamaRole() != null ? role.getNamaRole() : "");
        chkAksesKas.setSelected(role.isAksesKas());
        txtDeskripsi.setText(role.getDeskripsi() != null ? role.getDeskripsi() : "");
    }

    @Override
    public void clearForm() {
        txtNamaRole.setText("");
        chkAksesKas.setSelected(false);
        txtDeskripsi.setText("");
        txtNamaRole.requestFocusInWindow();
    }

    // ===== Getter input & komponen form =====

    public JTextField getTxtNamaRole() {
        return txtNamaRole;
    }

    public String getNamaRoleInput() {
        return txtNamaRole.getText();
    }

    public boolean isAksesKasSelected() {
        return chkAksesKas.isSelected();
    }

    public String getDeskripsiInput() {
        return txtDeskripsi.getText();
    }
}
