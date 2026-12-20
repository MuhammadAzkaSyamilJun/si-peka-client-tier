package com.sipeka.client.api;

/**
 * Exception spesifik ketika server merespons dengan status error (HTTP 4xx/5xx)
 * atau envelope JSON {"success": false}. Status 0 = respons tidak dikenali.
 */
public class ApiException extends Exception {
    private static final long serialVersionUID = 1L;

    private final int statusCode;

    public ApiException(int statusCode, String message) {
        super(message);
        this.statusCode = statusCode;
    }

    public int getStatusCode() {
        return statusCode;
    }
}
