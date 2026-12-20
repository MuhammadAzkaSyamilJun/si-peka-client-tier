package com.sipeka.client.view.master;

import com.sipeka.client.model.CabangGame;
import com.sipeka.client.util.CurrencyFormat;
import com.sipeka.client.view.component.AbstractCrudTab;
import com.sipeka.client.view.component.FormPanel;
import com.sipeka.client.view.component.UiFactory;

import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;

/**
 * View Tab "Cabang Game" (MVC): hanya menyusun komponen UI dan menyediakan
 * method pengisian tabel/form serta getter input untuk {@link com.sipeka.client.controller.CabangGameController}.
 */
public final class CabangGameTab extends AbstractCrudTab<CabangGame> {
    private static final long serialVersionUID = 1L;

    public static final int DEFAULT_TEAM_SIZE = 5;
    public static final int MAX_TEAM_SIZE = 10;
    private static final String[] COLUMNS = {"ID", "Nama Game", "Singkatan", "Ukuran Tim Inti", "Biaya Registrasi"};

    private final JTextField txtNamaGame = UiFactory.createTextField("Contoh: Mobile Legends: Bang Bang");
    private final JTextField txtSingkatan = UiFactory.createTextField("Contoh: MLBB");
    private final JSpinner spnUkuranTim = new JSpinner(new SpinnerNumberModel(DEFAULT_TEAM_SIZE, 1, MAX_TEAM_SIZE, 1));
    private final JTextField txtBiaya = UiFactory.createTextField("Contoh: 150.000");

    public CabangGameTab() {
        super("Master Cabang Game",
                "Kelola cabang game esports yang dipertandingkan beserta kuota pemain inti dan biaya pendaftaran.",
                COLUMNS);
        initializeUI();
    }

    @Override
    protected FormPanel createFormPanel() {
        return new FormPanel(2);
    }

    @Override
    protected void buildForm(FormPanel form) {
        form.addField("Nama Game", txtNamaGame);
        form.addField("Kode / Singkatan", txtSingkatan);
        form.addField("Ukuran Tim Inti (Pemain)", spnUkuranTim);
        form.addField("Biaya Registrasi (Rp)", txtBiaya);
    }

    @Override
    protected Object[] toRow(CabangGame game) {
        return new Object[]{
                game.getId(),
                game.getNamaGame(),
                game.getSingkatan(),
                game.getUkuranTimInti(),
                CurrencyFormat.format(game.getBiayaRegistrasi())
        };
    }

    @Override
    public void fillForm(CabangGame game) {
        txtNamaGame.setText(game.getNamaGame() != null ? game.getNamaGame() : "");
        txtSingkatan.setText(game.getSingkatan() != null ? game.getSingkatan() : "");
        spnUkuranTim.setValue(Math.max(1, Math.min(MAX_TEAM_SIZE, game.getUkuranTimInti())));
        txtBiaya.setText(CurrencyFormat.formatPlain(game.getBiayaRegistrasi()));
    }

    @Override
    public void clearForm() {
        txtNamaGame.setText("");
        txtSingkatan.setText("");
        spnUkuranTim.setValue(DEFAULT_TEAM_SIZE);
        txtBiaya.setText("");
        txtNamaGame.requestFocusInWindow();
    }

    // ===== Getter input & komponen form =====

    public JTextField getTxtNamaGame() {
        return txtNamaGame;
    }

    public String getNamaGameInput() {
        return txtNamaGame.getText();
    }

    public JTextField getTxtSingkatan() {
        return txtSingkatan;
    }

    public String getSingkatanInput() {
        return txtSingkatan.getText();
    }

    public int getUkuranTimInput() {
        return (Integer) spnUkuranTim.getValue();
    }

    public JTextField getTxtBiaya() {
        return txtBiaya;
    }

    public String getBiayaInput() {
        return txtBiaya.getText();
    }
}
