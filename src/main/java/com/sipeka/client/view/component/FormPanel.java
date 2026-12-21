package com.sipeka.client.view.component;

import com.sipeka.client.util.UiTheme;
import net.miginfocom.swing.MigLayout;

import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;

/**
 * Form multi-kolom bergaya web SaaS dengan label di atas input (top-aligned label)
 * dan jarak antar komponen yang lega.
 */
public class FormPanel extends JPanel {
    private static final long serialVersionUID = 1L;

    private static final int DEFAULT_COLUMNS = 3;
    private static final String FIELD_HEIGHT = "h 34!";

    private final int desktopColumns;
    private int activeColumns;

    public FormPanel() {
        this(DEFAULT_COLUMNS);
    }

    public FormPanel(int columns) {
        super(new MigLayout(
                buildLayoutConstraints(Math.max(1, columns)),
                buildColumnConstraints(Math.max(1, columns))));
        this.desktopColumns = Math.max(1, columns);
        this.activeColumns = this.desktopColumns;
        setOpaque(false);
    }

    public int getDesktopColumns() {
        return desktopColumns;
    }

    /** Mengubah jumlah kolom form secara dinamis saat panel di-resize. */
    public void setColumns(int columns) {
        int target = Math.max(1, columns);
        if (target == activeColumns) {
            return;
        }
        activeColumns = target;
        if (getLayout() instanceof MigLayout mig) {
            mig.setLayoutConstraints(buildLayoutConstraints(target));
            mig.setColumnConstraints(buildColumnConstraints(target));
            revalidate();
            repaint();
        }
    }

    private static String buildLayoutConstraints(int columns) {
        return "wrap " + columns + ", fillx, insets 4 0 4 0, gapx 18, gapy 12";
    }

    public void addField(String label, JComponent field) {
        add(createFieldBlock(label, field));
    }

    /** Field yang membentang penuh hingga ujung kanan baris form. */
    public void addFullWidth(String label, JComponent field) {
        add(createFieldBlock(label, field), "span, growx");
    }

    private static JPanel createFieldBlock(String labelText, JComponent field) {
        JPanel block = new JPanel(new MigLayout("wrap 1, fillx, insets 0, gapy 5", "[grow,fill]"));
        block.setOpaque(false);

        JLabel lbl = new JLabel(labelText);
        lbl.setFont(UiTheme.FONT_SMALL_BOLD);
        lbl.setForeground(UiTheme.TEXT_SUBTLE);
        block.add(lbl);

        if (field instanceof JLabel) {
            field.setFont(UiTheme.FONT_BODY_BOLD);
            block.add(field, "h 34!, aligny center");
        } else if (field instanceof JCheckBox checkBox) {
            checkBox.setOpaque(false);
            checkBox.setFont(UiTheme.FONT_BODY);
            checkBox.setForeground(UiTheme.TEXT_DARK);
            block.add(checkBox, FIELD_HEIGHT);
        } else {
            block.add(field, FIELD_HEIGHT);
        }
        return block;
    }

    private static String buildColumnConstraints(int columns) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < columns; i++) {
            sb.append("[grow,fill,170::]");
        }
        return sb.toString();
    }
}
