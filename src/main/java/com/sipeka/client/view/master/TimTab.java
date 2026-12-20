package com.sipeka.client.view.master;

import com.formdev.flatlaf.FlatClientProperties;
import com.sipeka.client.model.CabangGame;
import com.sipeka.client.model.Tim;
import com.sipeka.client.util.UiTheme;
import com.sipeka.client.view.component.AbstractCrudTab;
import com.sipeka.client.view.component.FormPanel;
import com.sipeka.client.view.component.PillLabel;
import com.sipeka.client.view.component.UiFactory;
import net.miginfocom.swing.MigLayout;

import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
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

    private static final String[] COLUMNS = {
            "ID", "Cabang", "Nama Tim", "Tag", "Kapten", "Kontak", "Status Bayar", "Kelayakan Tanding"
    };
    private static final int COL_STATUS_BAYAR = 6;
    private static final int COL_KELAYAKAN = 7;
    private static final CabangGame ALL_CABANG = new CabangGame(0, "Semua Cabang", "", 0, BigDecimal.ZERO);

    private final JComboBox<CabangGame> cmbCabang = new JComboBox<>();
    private final JTextField txtNamaTim = UiFactory.createTextField("Nama tim peserta");
    private final JTextField txtTag = UiFactory.createTextField("Tag tim, mis. PWV");
    private final JTextField txtKapten = UiFactory.createTextField("Nama kapten tim");
    private final JTextField txtKontak = UiFactory.createTextField("08xxxxxxxxxx");
    private final PillLabel lblStatusBayar = new PillLabel(Tim.STATUS_BELUM_LUNAS, SwingConstants.CENTER, 4, 12);
    private final PillLabel lblKelayakan = new PillLabel("BELUM LAYAK", SwingConstants.CENTER, 4, 12);
    private final JComboBox<CabangGame> cmbFilterCabang = new JComboBox<>();
    private final JTextField txtCari = UiFactory.createTextField("Cari nama tim, tag, atau kapten...");

    public TimTab() {
        super("Master Data Tim",
                "Pendaftaran tim baru dimulai dengan status BELUM_LUNAS dan berubah otomatis saat pembayaran divalidasi.",
                COLUMNS);
        initializeUI();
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
        txtCari.putClientProperty(FlatClientProperties.TEXT_FIELD_SHOW_CLEAR_BUTTON, true);

        JLabel lblFilter = new JLabel("Filter Cabang:");
        lblFilter.setFont(UiTheme.FONT_SMALL_BOLD);
        lblFilter.setForeground(UiTheme.TEXT_SUBTLE);

        JLabel lblSearch = new JLabel("Cari Tim:");
        lblSearch.setFont(UiTheme.FONT_SMALL_BOLD);
        lblSearch.setForeground(UiTheme.TEXT_SUBTLE);

        toolbar.add(lblFilter);
        toolbar.add(cmbFilterCabang, "w 210!, h 34!");
        toolbar.add(lblSearch, "gapleft 8");
        toolbar.add(txtCari, "w 240::, h 34!, growx");
    }

    @Override
    protected int[] statusColumns() {
        return new int[]{COL_STATUS_BAYAR, COL_KELAYAKAN};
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

    public void showReadOnlyStatus(String statusBayar, boolean layak) {
        String safeStatus = statusBayar != null ? statusBayar : Tim.STATUS_BELUM_LUNAS;
        boolean lunas = Tim.STATUS_LUNAS.equalsIgnoreCase(safeStatus);
        if (lunas) {
            lblStatusBayar.configure(safeStatus, UiTheme.SUCCESS, UiTheme.SUCCESS_BG, UiTheme.SUCCESS_BORDER);
        } else {
            lblStatusBayar.configure(safeStatus, UiTheme.DANGER, UiTheme.DANGER_BG, UiTheme.DANGER_BORDER);
        }
        if (layak) {
            lblKelayakan.configure(kelayakanLabel(true), UiTheme.SUCCESS, UiTheme.SUCCESS_BG, UiTheme.SUCCESS_BORDER);
        } else {
            lblKelayakan.configure(kelayakanLabel(false), UiTheme.DANGER, UiTheme.DANGER_BG, UiTheme.DANGER_BORDER);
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

    public JTextField getTxtCari() {
        return txtCari;
    }

    public String getSearchKeyword() {
        return txtCari.getText().trim();
    }
}
