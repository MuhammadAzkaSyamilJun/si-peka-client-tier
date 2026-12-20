package com.sipeka.client.view;

import java.util.Locale;

/**
 * Daftar menu sidebar. Visibilitas menu disesuaikan dengan role login dan flag akses_kas.
 */
public enum AppMenu {
    DASHBOARD("Dashboard", "Dashboard Utama", false),
    USER("Manajemen User", "Manajemen User", false),
    MASTER("Master Data", "Master Data", false),
    KOMPETISI("Kompetisi", "Kompetisi", false),
    PENGATURAN("Pengaturan", "Pengaturan", false),
    KAS("Transaksi & Kas", "Transaksi & Kas (Internal Panitia)", true),
    REPORT("Report (Laporan)", "Report / Laporan", false);

    private final String label;
    private final String title;
    private final boolean requiresAksesKas;

    AppMenu(String label, String title, boolean requiresAksesKas) {
        this.label = label;
        this.title = title;
        this.requiresAksesKas = requiresAksesKas;
    }

    public boolean isAllowed(boolean aksesKas) {
        return !requiresAksesKas || aksesKas;
    }

    public boolean isAllowed(String role, boolean aksesKas) {
        if (!isAllowed(aksesKas)) {
            return false;
        }
        if (role == null || role.isBlank()) {
            return true;
        }
        String r = role.trim().toLowerCase(Locale.ROOT);
        if (r.contains("admin")) {
            return true;
        }
        if (r.contains("bendahara")) {
            return this == DASHBOARD || this == MASTER || this == KOMPETISI || this == KAS || this == REPORT;
        }
        if (r.contains("operator")) {
            return this == DASHBOARD || this == MASTER || this == KOMPETISI || this == PENGATURAN || this == REPORT;
        }
        if (r.contains("peserta")) {
            return this == DASHBOARD || this == KOMPETISI || this == REPORT;
        }
        return true;
    }

    // ===== Getter =====

    public String getLabel() {
        return label;
    }

    public String getTitle() {
        return title;
    }

    public boolean isRequiresAksesKas() {
        return requiresAksesKas;
    }
}
