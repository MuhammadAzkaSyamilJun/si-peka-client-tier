package com.sipeka.client.util;

/**
 * Exception spesifik untuk kesalahan input form (bukan kesalahan jaringan).
 */
public class ValidationException extends Exception {
    private static final long serialVersionUID = 1L;

    public ValidationException(String message) {
        super(message);
    }
}
