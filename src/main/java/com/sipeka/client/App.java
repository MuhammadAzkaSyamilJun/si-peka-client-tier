package com.sipeka.client;

import com.sipeka.client.util.UiTheme;
import com.sipeka.client.view.LoginFrame;

import javax.swing.SwingUtilities;

/**
 * Entry point aplikasi SI-PEKA (Client Tier).
 * Seluruh pembuatan komponen Swing dijalankan di Event Dispatch Thread (EDT).
 */
public final class App {

    private App() {
        // Utility class: tidak untuk diinstansiasi
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            UiTheme.install();
            new LoginFrame().setVisible(true);
        });
    }
}
