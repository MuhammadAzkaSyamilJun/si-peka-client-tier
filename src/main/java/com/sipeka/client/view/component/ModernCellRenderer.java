package com.sipeka.client.view.component;

import com.sipeka.client.util.UiTheme;

import javax.swing.BorderFactory;
import javax.swing.JTable;
import javax.swing.border.Border;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.Component;

/**
 * Cell renderer tabel modern dengan padding lega serta efek hover & seleksi biru lembut (#EFF6FF).
 */
public class ModernCellRenderer extends DefaultTableCellRenderer {
    private static final long serialVersionUID = 1L;
    private static final Border CELL_PADDING = BorderFactory.createEmptyBorder(0, 12, 0, 12);

    @Override
    public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                   boolean hasFocus, int row, int column) {
        super.getTableCellRendererComponent(table, value, isSelected, false, row, column);
        setBorder(CELL_PADDING);
        setForeground(UiTheme.TEXT_DARK);
        if (isSelected) {
            setBackground(UiTheme.ACCENT_TINT);
        } else if (isHoveredRow(table, row)) {
            setBackground(UiTheme.ACCENT_TINT);
        } else {
            setBackground(UiTheme.CARD_BG);
        }
        return this;
    }

    static boolean isHoveredRow(JTable table, int row) {
        Object prop = table.getClientProperty(UiFactory.CLIENT_PROP_HOVER_ROW);
        return prop instanceof Integer hovered && hovered == row;
    }
}
