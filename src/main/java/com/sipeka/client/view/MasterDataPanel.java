package com.sipeka.client.view;

import com.formdev.flatlaf.FlatClientProperties;
import com.sipeka.client.controller.CabangGameController;
import com.sipeka.client.controller.PemainController;
import com.sipeka.client.controller.TimController;
import com.sipeka.client.view.master.CabangGameTab;
import com.sipeka.client.view.master.PemainTab;
import com.sipeka.client.view.master.TimTab;
import net.miginfocom.swing.MigLayout;

import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import java.awt.Color;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;

/**
 * Modul 2 — Master Data (PIC: Nana Irawan): Cabang Game, Data Tim, Data Pemain (Roster).
 * Menyusun tab View dengan gaya underline modern FlatLaf dan menghubungkannya
 * ke masing-masing Controller MVC.
 */
public class MasterDataPanel extends JPanel {
    private static final long serialVersionUID = 1L;

    private static final int COMPACT_MAX_WIDTH = 640;
    private static final int MEDIUM_MAX_WIDTH = 1024;

    private final JTabbedPane tabs = new JTabbedPane();
    private final CabangGameTab cabangGameTab = new CabangGameTab();
    private final TimTab timTab = new TimTab();
    private final PemainTab pemainTab = new PemainTab();
    private final transient CabangGameController cabangGameController;
    private final transient TimController timController;
    private final transient PemainController pemainController;
    private int currentBreakpoint = -1;

    public MasterDataPanel() {
        initializeUI();
        this.cabangGameController = new CabangGameController(cabangGameTab);
        this.timController = new TimController(timTab);
        this.pemainController = new PemainController(pemainTab);
        setupEventHandlers();
        loadInitialData();
    }

    private void initializeUI() {
        setLayout(new MigLayout("fill, insets 16 24 20 24", "[grow,fill]", "[grow,fill]"));
        setOpaque(true);
        setBackground(new Color(0x0B1120));
        tabs.setOpaque(true);
        tabs.setBackground(new Color(0x1E293B));
        tabs.putClientProperty(FlatClientProperties.TABBED_PANE_TAB_TYPE,
                FlatClientProperties.TABBED_PANE_TAB_TYPE_UNDERLINED);
        tabs.putClientProperty(FlatClientProperties.STYLE,
                "tabHeight: 40; tabSelectionHeight: 3; background: #1E293B; foreground: #94A3B8; "
                        + "selectedBackground: #161F33; selectedForeground: #F8FAFC; "
                        + "underlineColor: #5B6CFA; inactiveUnderlineColor: #1E293B; hoverColor: #161F33");
        tabs.addTab("Cabang Game", cabangGameTab);
        tabs.addTab("Data Tim", timTab);
        tabs.addTab("Data Pemain (Roster)", pemainTab);
        add(tabs);
    }

    private void setupEventHandlers() {
        tabs.addChangeListener(e -> onTabChanged());
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                applyResponsiveLayout(getWidth());
            }
        });
    }

    private void applyResponsiveLayout(int width) {
        if (width <= 0) {
            return;
        }
        int breakpoint = width <= COMPACT_MAX_WIDTH ? 0 : (width <= MEDIUM_MAX_WIDTH ? 1 : 2);
        if (breakpoint == currentBreakpoint) {
            return;
        }
        currentBreakpoint = breakpoint;
        if (getLayout() instanceof MigLayout mig) {
            String insets = switch (breakpoint) {
                case 0 -> "fill, insets 8 10 12 10";
                case 1 -> "fill, insets 12 16 16 16";
                default -> "fill, insets 16 24 20 24";
            };
            mig.setLayoutConstraints(insets);
            revalidate();
            repaint();
        }
    }

    private void loadInitialData() {
        tabs.setSelectedComponent(cabangGameTab);
    }

    private void onTabChanged() {
        if (tabs.getSelectedComponent() == timTab) {
            timController.refreshCabang();
        } else if (tabs.getSelectedComponent() == pemainTab) {
            pemainController.refreshTim();
        }
    }

    /** Memuat ulang data cabang game, tim, dan pemain (mis. saat menerima event WebSocket realtime). */
    public void refreshAll() {
        cabangGameController.reload("Sinkronisasi realtime");
        timController.reload("Sinkronisasi realtime");
        pemainController.reload("Sinkronisasi realtime");
    }

    // ===== Getter =====

    public CabangGameTab getCabangGameTab() {
        return cabangGameTab;
    }

    public TimTab getTimTab() {
        return timTab;
    }

    public PemainTab getPemainTab() {
        return pemainTab;
    }

    public CabangGameController getCabangGameController() {
        return cabangGameController;
    }

    public TimController getTimController() {
        return timController;
    }

    public PemainController getPemainController() {
        return pemainController;
    }
}
