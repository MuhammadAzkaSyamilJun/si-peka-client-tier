package com.sipeka.client.view.component;

import com.sipeka.client.util.UiTheme;
import net.miginfocom.swing.MigLayout;

import javax.swing.JPanel;

/**
 * Penanda sementara untuk modul milik PIC lain. Ganti dengan panel aslinya
 * cukup 1 baris di {@code MainFrame.registerModules()}.
 */
public class ModulePlaceholderPanel extends JPanel {
    private static final long serialVersionUID = 1L;

    public ModulePlaceholderPanel(String moduleName, String pic) {
        setLayout(new MigLayout("fill, insets 16", "[grow,fill]", "[grow,fill]"));
        setOpaque(false);
        JPanel card = UiFactory.createCard(new MigLayout("wrap 1, align center center, gapy 8", "[center]"));
        card.add(UiFactory.createLabel(moduleName, "h2", UiTheme.TEXT_DARK));
        card.add(UiFactory.createLabel("PIC: " + pic, "large", UiTheme.ACCENT));
        card.add(UiFactory.createMuted("Panel modul ini sedang dikembangkan oleh PIC terkait."));
        add(card);
    }
}
