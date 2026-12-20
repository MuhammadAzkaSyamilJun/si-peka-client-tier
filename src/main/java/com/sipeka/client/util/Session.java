package com.sipeka.client.util;

import com.sipeka.client.model.LoginResult;
import com.sipeka.client.model.User;

/**
 * SRP: menyimpan state user yang sedang login (global, satu sesi per aplikasi).
 * Field bersifat volatile karena token dibaca oleh background thread (SwingWorker).
 * Default aksesKas = false (prinsip least privilege).
 */
public final class Session {
    private static volatile User currentUser;
    private static volatile boolean aksesKas;
    private static volatile String token;
    private static volatile boolean offlineMode;

    private Session() {
        // Utility class
    }

    public static void start(LoginResult result) {
        currentUser = result.user();
        aksesKas = result.aksesKas();
        token = result.token();
        offlineMode = result.offline();
    }

    public static void clear() {
        currentUser = null;
        aksesKas = false;
        token = null;
        offlineMode = false;
    }

    public static boolean isLoggedIn() {
        return currentUser != null;
    }

    // ===== Getter =====

    public static User getCurrentUser() {
        return currentUser;
    }

    public static int getUserId() {
        User user = currentUser;
        return user != null ? user.getId() : 0;
    }

    public static String getUsername() {
        User user = currentUser;
        return user != null ? user.getUsername() : null;
    }

    public static String getNama() {
        User user = currentUser;
        return user != null ? user.getNamaLengkap() : null;
    }

    public static String getRole() {
        User user = currentUser;
        return user != null ? user.getNamaRole() : null;
    }

    public static boolean hasAksesKas() {
        return aksesKas;
    }

    public static String getToken() {
        return token;
    }

    public static boolean isOfflineMode() {
        return offlineMode;
    }
}
