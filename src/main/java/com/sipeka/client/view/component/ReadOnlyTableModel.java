package com.sipeka.client.view.component;

import javax.swing.table.DefaultTableModel;

/**
 * DefaultTableModel read-only. Tipe kolom dideteksi dari data agar
 * row sorter mengurutkan angka secara numerik (bukan alfabetis).
 */
public class ReadOnlyTableModel extends DefaultTableModel {
    private static final long serialVersionUID = 1L;

    public ReadOnlyTableModel(String[] columns) {
        super(columns, 0);
    }

    @Override
    public boolean isCellEditable(int row, int column) {
        return false;
    }

    @Override
    public Class<?> getColumnClass(int columnIndex) {
        for (int row = 0; row < getRowCount(); row++) {
            Object value = getValueAt(row, columnIndex);
            if (value != null) {
                return value.getClass();
            }
        }
        return Object.class;
    }
}
