package com.sipeka.client.view;

import com.sipeka.client.App;
import com.sipeka.client.api.ApiClient;
import com.sipeka.client.api.RealtimeClient;
import com.sipeka.client.controller.KompetisiController;
import com.sipeka.client.controller.PengaturanController;
import com.sipeka.client.util.ErrorHandler;
import com.sipeka.client.util.Session;
import com.sipeka.client.util.UiTheme;
import com.sipeka.client.view.component.PillLabel;
import com.sipeka.client.view.component.SidebarPanel;
import com.sipeka.client.view.component.UiFactory;
import com.sipeka.client.worker.ApiWorker;
import net.miginfocom.swing.MigLayout;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.Locale;

/**
 * Frame utama aplikasi SI-PEKA bergaya web dashboard SaaS:
 * sidebar gelap elegan (#0F172A) dengan ikon vektor, topbar elastis yang tidak pernah terpotong,
 * pill status koneksi ("Online" / "Offline"), chip info user login, serta listener WebSocket realtime.
 */
public class MainFrame extends JFrame {
    private static final long serialVersionUID = 1L;

    private static final int HEADER_HEIGHT = 66;

    private final CardLayout cardLayout = new CardLayout();
    private final JPanel contentPanel = new JPanel(cardLayout);
    private final JLabel lblTitle = UiFactory.createPageTitle("Dashboard Utama");
    private final JLabel lblBreadcrumb = UiFactory.createMuted("SI-PEKA  /  Dashboard");
    private final PillLabel lblServerStatus = new PillLabel("● Memeriksa...");
    private final SidebarPanel sidebar = new SidebarPanel(Session.hasAksesKas());

    private final DashboardPanel dashboardPanel = new DashboardPanel();
    private final KompetisiPanel kompetisiPanel = new KompetisiPanel();
    private final KompetisiController kompetisiController = new KompetisiController(kompetisiPanel);
    private final ReportPanel reportPanel = new ReportPanel();
    private UserManagementPanel userManagementPanel;
    private MasterDataPanel masterDataPanel;
    private PengaturanPanel pengaturanPanel;
    private PengaturanController pengaturanController;
    private KasPanel kasPanel;
    private transient RealtimeClient realtimeClient;

    public MainFrame() {
        initializeUI();
        setupEventHandlers();
        loadInitialData();
    }

    private void initializeUI() {
        setTitle("SI-PEKA — Sistem Pengelolaan Kompetisi Esports & Kas");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1280, 760);
        setMinimumSize(new Dimension(1024, 650));
        setLocationRelativeTo(null);
        setExtendedState(JFrame.MAXIMIZED_BOTH);

        setLayout(new BorderLayout(0, 0));
        add(sidebar, BorderLayout.WEST);
        add(buildRightArea(), BorderLayout.CENTER);
    }

    private void setupEventHandlers() {
        sidebar.setOnMenuSelected(this::showMenu);
        sidebar.setOnLogout(this::logout);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                stopRealtime();
            }
        });
    }

    private void loadInitialData() {
        showMenu(AppMenu.DASHBOARD);
        updateServerStatus();
        if (!Session.isOfflineMode()) {
            startRealtime();
        }
    }

    private JPanel buildRightArea() {
        JPanel right = new JPanel(new BorderLayout(0, 0));
        right.setBackground(new Color(0x0B0A14));
        contentPanel.setOpaque(false);
        contentPanel.setMinimumSize(new Dimension(0, 0));
        registerModules();
        right.add(buildHeader(), BorderLayout.NORTH);
        right.add(contentPanel, BorderLayout.CENTER);
        return right;
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new MigLayout(
                "fill, insets 0 24 0 24, gapx 14",
                "[0::, grow, fill][pref!][pref!]",
                "[center]"));
        header.setBackground(new Color(0x131120));
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(0x26213E)));
        header.setPreferredSize(new Dimension(0, HEADER_HEIGHT));

        lblTitle.setForeground(new Color(0xF8FAFC));
        lblBreadcrumb.setForeground(new Color(0x94A3B8));
        JPanel titleStack = new JPanel(new MigLayout("wrap 1, insets 0, gapy 1", "[0::, grow, fill]"));
        titleStack.setOpaque(false);
        titleStack.add(lblTitle);
        titleStack.add(lblBreadcrumb);

        header.add(titleStack);
        header.add(lblServerStatus);
        header.add(buildHeaderUserChip());
        return header;
    }

    private JPanel buildHeaderUserChip() {
        String nama = Session.getNama() != null ? Session.getNama() : "Pengguna";
        String role = Session.getRole() != null ? Session.getRole() : "Panitia";

        JPanel chip = new JPanel(new MigLayout("insets 4 4 4 12, gapx 10", "[32!][pref!]", "[center]"));
        chip.setOpaque(false);
        chip.setBorder(BorderFactory.createMatteBorder(0, 1, 0, 0, new Color(0x26213E)));

        String initials = extractInitials(nama);
        PillLabel avatar = new PillLabel(initials, SwingConstants.CENTER, 0, 0);
        avatar.setArc(999);
        avatar.configure(initials, Color.WHITE, new Color(0x7C3AED), new Color(0x8B5CF6));

        JPanel info = new JPanel(new MigLayout("wrap 1, insets 0, gapy 0"));
        info.setOpaque(false);
        JLabel lblNama = new JLabel(nama);
        lblNama.setFont(UiTheme.FONT_BODY_BOLD);
        lblNama.setForeground(new Color(0xF8FAFC));
        JLabel lblRole = new JLabel(role);
        lblRole.setFont(UiTheme.FONT_SMALL);
        lblRole.setForeground(new Color(0x94A3B8));
        info.add(lblNama);
        info.add(lblRole);

        chip.add(avatar, "w 32!, h 32!");
        chip.add(info);
        return chip;
    }

    private static String extractInitials(String fullName) {
        String trimmed = fullName == null ? "" : fullName.trim();
        if (trimmed.isEmpty()) {
            return "U";
        }
        String[] parts = trimmed.split("\\s+");
        if (parts.length == 1) {
            return parts[0].substring(0, 1).toUpperCase(Locale.ROOT);
        }
        return (parts[0].substring(0, 1) + parts[1].substring(0, 1)).toUpperCase(Locale.ROOT);
    }

    /** Mendaftarkan panel tiap PIC sesuai role dan akses_kas user yang sedang login. */
    private void registerModules() {
        String role = Session.getRole();
        boolean aksesKas = Session.hasAksesKas();

        registerModule(AppMenu.DASHBOARD, dashboardPanel);
        if (AppMenu.USER.isAllowed(role, aksesKas)) {
            userManagementPanel = new UserManagementPanel();
            registerModule(AppMenu.USER, userManagementPanel);
        }
        if (AppMenu.MASTER.isAllowed(role, aksesKas)) {
            masterDataPanel = new MasterDataPanel();
            registerModule(AppMenu.MASTER, masterDataPanel);
        }
        if (AppMenu.KOMPETISI.isAllowed(role, aksesKas)) {
            registerModule(AppMenu.KOMPETISI, kompetisiPanel);
        }
        if (AppMenu.PENGATURAN.isAllowed(role, aksesKas)) {
            pengaturanPanel = new PengaturanPanel();
            pengaturanController = new PengaturanController(pengaturanPanel);
            registerModule(AppMenu.PENGATURAN, pengaturanPanel);
        }
        if (AppMenu.KAS.isAllowed(role, aksesKas)) {
            kasPanel = new KasPanel();
            registerModule(AppMenu.KAS, kasPanel);
        }
        if (AppMenu.REPORT.isAllowed(role, aksesKas)) {
            registerModule(AppMenu.REPORT, reportPanel);
        }
    }

    private void registerModule(AppMenu menu, JComponent panel) {
        contentPanel.add(panel, menu.name());
    }

    private void showMenu(AppMenu menu) {
        if (!menu.isAllowed(Session.getRole(), Session.hasAksesKas()) || !sidebar.isMenuVisible(menu)) {
            return;
        }
        sidebar.setActiveMenu(menu);
        lblTitle.setText(menu.getTitle());
        lblBreadcrumb.setText("SI-PEKA  /  " + menu.getLabel());
        cardLayout.show(contentPanel, menu.name());
    }

    private void updateServerStatus() {
        String baseUrl = ApiClient.getInstance().getBaseUrl();
        lblServerStatus.configure("● Memeriksa...",
                new Color(0x94A3B8), new Color(0x161F33), new Color(0x1E293B));
        lblServerStatus.setToolTipText("Memeriksa koneksi ke " + baseUrl);
        lblServerStatus.revalidate();

        ApiWorker.run(() -> ApiClient.getInstance().get("/cabang-game"),
                ignored -> {
                    if (Session.isOfflineMode()) {
                        lblServerStatus.configure("● Online (Demo)",
                                new Color(0xFBBF24), new Color(0x451A03), new Color(0xB45309));
                    } else {
                        lblServerStatus.configure("● Online",
                                new Color(0x10B981), new Color(0x064E3B), new Color(0x059669));
                    }
                    lblServerStatus.setToolTipText("Terhubung ke " + baseUrl);
                    lblServerStatus.revalidate();
                },
                error -> {
                    lblServerStatus.configure("● Offline",
                            new Color(0xEF4444), new Color(0x450A0A), new Color(0x991B1B));
                    lblServerStatus.setToolTipText(ErrorHandler.describe(error));
                    lblServerStatus.revalidate();
                });
    }

    private void startRealtime() {
        realtimeClient = new RealtimeClient(this::handleRealtimeEvent, this::updateRealtimeBadge);
        realtimeClient.start();
    }

    private void updateRealtimeBadge(boolean connected) {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(() -> updateRealtimeBadge(connected));
            return;
        }
        if (connected) {
            lblServerStatus.configure("● Online",
                    new Color(0x10B981), new Color(0x064E3B), new Color(0x059669));
            lblServerStatus.setToolTipText("WebSocket Realtime aktif & terhubung");
        } else {
            lblServerStatus.configure("● Offline",
                    new Color(0xEF4444), new Color(0x450A0A), new Color(0x991B1B));
            lblServerStatus.setToolTipText("WebSocket Realtime terputus / tidak aktif");
        }
        lblServerStatus.revalidate();
        lblServerStatus.repaint();
    }

    private void stopRealtime() {
        if (realtimeClient != null) {
            realtimeClient.stop();
            realtimeClient = null;
        }
    }

    private void handleRealtimeEvent(String event) {
        if (event == null || event.isBlank()) {
            return;
        }
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(() -> handleRealtimeEvent(event));
            return;
        }
        if (event.startsWith("role:") || event.startsWith("user:")) {
            if (userManagementPanel != null) {
                userManagementPanel.refreshAll();
            }
            return;
        }
        if (event.startsWith("cabang_game:") || event.startsWith("tim:") || event.startsWith("pemain:")) {
            if (masterDataPanel != null) {
                masterDataPanel.refreshAll();
            }
            dashboardPanel.reload();
            return;
        }
        switch (event) {
            case "FASE_UPDATED", "PERTANDINGAN_UPDATED", "KLASEMEN_UPDATED" -> {
                kompetisiController.reload();
                dashboardPanel.reload();
                reportPanel.reload();
            }
            case "PENGATURAN_UPDATED" -> {
                if (pengaturanController != null) {
                    pengaturanController.reload();
                }
            }
            case "KAS_UPDATED", "VALIDASI_UPDATED" -> {
                if (kasPanel != null) {
                    kasPanel.reload();
                }
                dashboardPanel.reload();
                reportPanel.reload();
            }
            default -> {
                // Event tidak dikenal: abaikan
            }
        }
    }

    private void logout() {
        int choice = JOptionPane.showConfirmDialog(this, "Keluar dari akun " + Session.getUsername() + "?",
                "Konfirmasi Logout", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (choice == JOptionPane.YES_OPTION) {
            stopRealtime();
            Session.clear();
            dispose();
            new LoginFrame().setVisible(true);
        }
    }

    public static void main(String[] args) {
        App.main(args);
    }
}
