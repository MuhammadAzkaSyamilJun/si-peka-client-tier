package com.sipeka.client.view.master;

import com.sipeka.client.model.CabangGame;
import com.sipeka.client.util.CurrencyFormat;
import com.sipeka.client.view.UserManagementPanel;
import com.sipeka.client.view.component.AbstractCrudTab;
import com.sipeka.client.view.component.FormPanel;
import com.sipeka.client.view.component.UiFactory;
import net.miginfocom.swing.MigLayout;

import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.ComponentListener;

/**
 * View Tab "Cabang Game" (MVC): hanya menyusun komponen UI dan menyediakan
 * method pengisian tabel/form serta getter input untuk {@link com.sipeka.client.controller.CabangGameController}.
 */
public final class CabangGameTab extends AbstractCrudTab<CabangGame> {
    private static final long serialVersionUID = 1L;

    public static final int DEFAULT_TEAM_SIZE = 5;
    public static final int MAX_TEAM_SIZE = 10;
    private static final int COMPACT_MAX_WIDTH = 640;
    private static final int MEDIUM_MAX_WIDTH = 1024;
    private static final String[] COLUMNS = {"ID", "Nama Game", "Singkatan", "Ukuran Tim Inti", "Biaya Registrasi"};

    private FormPanel formPanel;
    private int currentBreakpoint = -1;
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
