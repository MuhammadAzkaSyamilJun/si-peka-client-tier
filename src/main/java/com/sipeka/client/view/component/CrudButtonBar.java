package com.sipeka.client.view.component;

import net.miginfocom.swing.MigLayout;

import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JPanel;

/**
 * Baris tombol CRUD bergaya SaaS:
 * Simpan (Biru Primary) | Ubah (Amber) | Hapus (Merah Soft/Danger) | Bersihkan & Refresh (Outline).
 */
public class CrudButtonBar extends JPanel {
    private static final long serialVersionUID = 1L;

    private final JButton btnSimpan = UiFactory.createPrimaryButton("Simpan Data");
    private final JButton btnUbah = UiFactory.createWarningButton("Ubah");
    private final JButton btnHapus = UiFactory.createDangerButton("Hapus");
    private final JButton btnBersihkan = UiFactory.createSecondaryButton("Bersihkan");
    private final JButton btnRefresh = UiFactory.createSecondaryButton("Refresh");
    private final JPanel extraPanel = new JPanel(new MigLayout("insets 0, gapx 8", "[]", "[34!]"));
    private boolean editMode;

    public CrudButtonBar() {
        super(new MigLayout("fillx, insets 2 0 4 0, gapx 8, hidemode 3", "[][][]push[][][]", "[34!]"));
        initializeUI();
    }

    private void initializeUI() {
        setOpaque(false);
        extraPanel.setOpaque(false);
        extraPanel.setVisible(false);
        add(btnSimpan);
        add(btnUbah);
        add(btnHapus);
        add(btnBersihkan);
        add(btnRefresh);
        add(extraPanel);
        setEditMode(false);
    }

    public void addExtraComponent(JComponent component) {
        extraPanel.add(component);
        extraPanel.setVisible(true);
    }

    /** Mode tambah: Simpan aktif. Mode edit (baris dipilih): Ubah & Hapus aktif. */
    public void setEditMode(boolean editing) {
        this.editMode = editing;
        btnSimpan.setEnabled(!editing);
        btnUbah.setEnabled(editing);
        btnHapus.setEnabled(editing);
        btnBersihkan.setEnabled(true);
        btnRefresh.setEnabled(true);
    }

    /** Menonaktifkan tombol selama request berjalan, lalu memulihkan state sebelumnya. */
    public void setBusy(boolean busy) {
        if (busy) {
            btnSimpan.setEnabled(false);
            btnUbah.setEnabled(false);
            btnHapus.setEnabled(false);
            btnBersihkan.setEnabled(false);
            btnRefresh.setEnabled(false);
        } else {
            setEditMode(editMode);
        }
    }

    // ===== Getter =====

    public JButton getBtnSimpan() {
        return btnSimpan;
    }

    public JButton getBtnUbah() {
        return btnUbah;
    }

    public JButton getBtnHapus() {
        return btnHapus;
    }

    public JButton getBtnBersihkan() {
        return btnBersihkan;
    }

    public JButton getBtnRefresh() {
        return btnRefresh;
    }
}
