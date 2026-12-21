package com.sipeka.client.view.component;

import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

/**
 * DocumentListener fungsional agar bisa ditulis sebagai lambda:
 * {@code field.getDocument().addDocumentListener((SimpleDocumentListener) e -> ...);}
 */
@FunctionalInterface
public interface SimpleDocumentListener extends DocumentListener {

    void update(DocumentEvent event);

    @Override
    default void insertUpdate(DocumentEvent event) {
        update(event);
    }

    @Override
    default void removeUpdate(DocumentEvent event) {
        update(event);
    }

    @Override
    default void changedUpdate(DocumentEvent event) {
        update(event);
    }
}
