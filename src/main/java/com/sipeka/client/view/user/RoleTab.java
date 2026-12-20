package com.sipeka.client.view.user;

import com.sipeka.client.model.Role;
import com.sipeka.client.view.component.AbstractCrudTab;
import com.sipeka.client.view.component.FormPanel;
import com.sipeka.client.view.component.UiFactory;

import javax.swing.JCheckBox;
import javax.swing.JTextField;

/**
 * View Tab "Role & Hak Akses" (MVC): hanya menyusun komponen UI dan menyediakan
 * method pengisian tabel/form serta getter input untuk {@link com.sipeka.client.controller.RoleController}.
 */
public final class RoleTab extends AbstractCrudTab<Role> {
    private static final long serialVersionUID = 1L;

    private static final String[] COLUMNS = {"ID", "Nama Role", "Akses Kas Internal", "Deskripsi"};
    private static final int COL_AKSES_KAS = 2;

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
    protected FormPanel createFormPanel() {
        return new FormPanel(2);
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
