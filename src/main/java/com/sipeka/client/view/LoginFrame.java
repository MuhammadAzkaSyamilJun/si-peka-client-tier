package com.sipeka.client.view;

import com.formdev.flatlaf.FlatClientProperties;
import com.sipeka.client.api.ApiClient;
import com.sipeka.client.api.ApiException;
import com.sipeka.client.model.LoginResult;
import com.sipeka.client.service.AuthService;
import com.sipeka.client.util.ErrorHandler;
import com.sipeka.client.util.Session;
import com.sipeka.client.util.UiTheme;
import com.sipeka.client.view.component.PillLabel;
import com.sipeka.client.view.component.UiFactory;
import com.sipeka.client.worker.ApiWorker;
import net.miginfocom.swing.MigLayout;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JSeparator;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.net.HttpURLConnection;
import java.util.Arrays;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Halaman login bergaya web SaaS modern:
 * kartu putih bersih di tengah kanvas #F8FAFC dengan border halus #E2E8F0,
 * branding SI-PEKA yang tegas, input tinggi 38px, serta tombol Login full-width biru.
 */
public class LoginFrame extends JFrame {
    private static final long serialVersionUID = 1L;
    private static final Logger LOGGER = Logger.getLogger(LoginFrame.class.getName());

    private static final String CARD_STYLE = "arc: 16; border: 1,1,1,1,#E2E8F0,1,16";
    private static final String BTN_LOGIN_TEXT = "Masuk ke Dashboard";

    private final transient AuthService authService = new AuthService();
    private final JTextField txtUsername = UiFactory.createTextField("Masukkan username Anda");
    private final JPasswordField txtPassword = new JPasswordField();
    private final JButton btnLogin = UiFactory.createPrimaryButton(BTN_LOGIN_TEXT);
    private final JLabel lblStatus = new JLabel(" ", SwingConstants.CENTER);

    public LoginFrame() {
        initializeUI();
        setupEventHandlers();
        loadInitialData();
    }

    private void initializeUI() {
        setTitle("Masuk — SI-PEKA");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(940, 620);
        setMinimumSize(new Dimension(520, 560));
        setLocationRelativeTo(null);

        JPanel canvas = new JPanel(new MigLayout("fill, wrap 1, insets 24", "[grow,center]", "push[]16[]push"));
        canvas.setBackground(UiTheme.BG_LIGHT);
        canvas.add(buildLoginCard(), "w 420!");
        canvas.add(UiFactory.createMuted("Polindra Esports League • Sistem Pengelolaan Kompetisi & Kas 2026"));
        setContentPane(canvas);
    }

    private void setupEventHandlers() {
        btnLogin.addActionListener(e -> attemptLogin());
        getRootPane().setDefaultButton(btnLogin);
    }

    private void loadInitialData() {
        showStatus("Server API: " + ApiClient.getInstance().getBaseUrl(), UiTheme.TEXT_MUTED);
        SwingUtilities.invokeLater(txtUsername::requestFocusInWindow);
    }

    private JPanel buildLoginCard() {
        JPanel card = new JPanel(new MigLayout("wrap 1, fillx, insets 36 36 30 36, gapy 6", "[grow,fill]"));
        card.setBackground(UiTheme.CARD_BG);
        card.putClientProperty(FlatClientProperties.STYLE, CARD_STYLE);

        PillLabel brandIcon = new PillLabel("SP", SwingConstants.CENTER, 0, 0);
        brandIcon.setArc(14);
        brandIcon.setFont(new Font(UiTheme.FONT_FAMILY, Font.BOLD, 17));
        brandIcon.configure("SP", Color.WHITE, UiTheme.ACCENT, UiTheme.ACCENT);

        JLabel lblBrand = new JLabel("SI-PEKA", SwingConstants.CENTER);
        lblBrand.setFont(new Font(UiTheme.FONT_FAMILY, Font.BOLD, 24));
        lblBrand.setForeground(UiTheme.TEXT_DARK);

        JLabel lblSubtitle = new JLabel("Masuk untuk mengelola kompetisi esports & buku kas", SwingConstants.CENTER);
        lblSubtitle.setFont(UiTheme.FONT_BODY);
        lblSubtitle.setForeground(UiTheme.TEXT_MUTED);

        JSeparator separator = new JSeparator();
        separator.setForeground(UiTheme.BORDER);

        JLabel lblUser = createFieldLabel("Username");
        JLabel lblPass = createFieldLabel("Password");

        txtPassword.putClientProperty(FlatClientProperties.PLACEHOLDER_TEXT, "Masukkan password");
        txtPassword.putClientProperty(FlatClientProperties.STYLE, "showRevealButton: true");

        lblStatus.setFont(UiTheme.FONT_SMALL);

        card.add(brandIcon, "w 46!, h 46!, alignx center, gapbottom 6");
        card.add(lblBrand, "alignx center");
        card.add(lblSubtitle, "alignx center, gapbottom 10");
        card.add(separator, "gapy 4 10");
        card.add(lblUser);
        card.add(txtUsername, "h 38!, gapbottom 6");
        card.add(lblPass);
        card.add(txtPassword, "h 38!, gapbottom 12");
        card.add(btnLogin, "h 40!, growx");
        card.add(lblStatus, "gapy 8 0, growx");
        return card;
    }

    private static JLabel createFieldLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(UiTheme.FONT_SMALL_BOLD);
        label.setForeground(UiTheme.TEXT_SUBTLE);
        return label;
    }

    // ===== Method bisnis =====

    private void attemptLogin() {
        String username = txtUsername.getText().trim();
        char[] password = txtPassword.getPassword();
        if (username.isEmpty() || password.length == 0) {
            Arrays.fill(password, '\0');
            showStatus("Username dan password wajib diisi.", UiTheme.DANGER);
            return;
        }
        setLoading(true);
        ApiWorker.run(() -> authService.login(username, password),
                result -> {
                    Arrays.fill(password, '\0');
                    openMainFrame(result);
                },
                error -> handleLoginFailure(error, username, password));
    }

    private void handleLoginFailure(Exception error, String username, char[] password) {
        try {
            setLoading(false);
            if (isInvalidCredential(error)) {
                showStatus("Username atau password salah.", UiTheme.DANGER);
                txtPassword.selectAll();
                txtPassword.requestFocusInWindow();
            } else if (ErrorHandler.canUseSampleData(error)) {
                offerOfflineLogin(username, password);
            } else {
                LOGGER.log(Level.WARNING, "Login gagal", error);
                showStatus(ErrorHandler.describe(error), UiTheme.DANGER);
            }
        } finally {
            Arrays.fill(password, '\0');
        }
    }

    private static boolean isInvalidCredential(Exception error) {
        return error instanceof ApiException apiError
                && (apiError.getStatusCode() == HttpURLConnection.HTTP_UNAUTHORIZED
                || apiError.getStatusCode() == HttpURLConnection.HTTP_FORBIDDEN);
    }

    private void offerOfflineLogin(String username, char[] password) {
        int choice = JOptionPane.showConfirmDialog(this,
                "<html>Server API <b>" + ApiClient.getInstance().getBaseUrl() + "</b> belum aktif.<br>"
                        + "Masuk dengan <b>Mode Offline</b> (akun demo &amp; data sampel)?<br><br>"
                        + "Akun demo: admin/admin123, bendahara/bendahara123,<br>"
                        + "operator/operator123, peserta/peserta123</html>",
                "Server Tidak Tersedia", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (choice != JOptionPane.YES_OPTION) {
            showStatus("Server API belum aktif. Jalankan server PHP lalu coba lagi.", UiTheme.WARNING);
            return;
        }
        authService.loginOffline(username, password).ifPresentOrElse(
                this::openMainFrame,
                () -> showStatus("Akun demo tidak dikenal (lihat daftar akun demo).", UiTheme.DANGER));
    }

    private void openMainFrame(LoginResult result) {
        if (!result.user().isActiveAccount()) {
            setLoading(false);
            showStatus("Akun Anda dinonaktifkan. Hubungi panitia.", UiTheme.DANGER);
            return;
        }
        Session.start(result);
        dispose();
        new MainFrame().setVisible(true);
    }

    private void setLoading(boolean loading) {
        btnLogin.setEnabled(!loading);
        btnLogin.setText(loading ? "Memverifikasi..." : BTN_LOGIN_TEXT);
        txtUsername.setEnabled(!loading);
        txtPassword.setEnabled(!loading);
        setCursor(Cursor.getPredefinedCursor(loading ? Cursor.WAIT_CURSOR : Cursor.DEFAULT_CURSOR));
        if (loading) {
            showStatus("Menghubungi server...", UiTheme.TEXT_MUTED);
        }
    }

    private void showStatus(String message, Color color) {
        lblStatus.setText(message);
        lblStatus.setForeground(color);
    }
}
