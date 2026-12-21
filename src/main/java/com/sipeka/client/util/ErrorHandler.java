package com.sipeka.client.util;

import com.google.gson.JsonParseException;
import com.sipeka.client.api.ApiClient;
import com.sipeka.client.api.ApiException;

import java.io.IOException;
import java.net.ConnectException;
import java.net.HttpURLConnection;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;

/**
 * SRP: menerjemahkan exception teknis menjadi pesan yang mudah dipahami user
 * dan menentukan kapan aplikasi boleh beralih ke data sampel (mode offline).
 */
public final class ErrorHandler {

    private ErrorHandler() {
        // Utility class
    }

    /** Server tidak bisa dihubungi (koneksi ditolak/timeout) atau gateway bermasalah. */
    public static boolean isServiceUnavailable(Throwable error) {
        if (error instanceof IOException) {
            return true;
        }
        if (error instanceof ApiException apiError) {
            int code = apiError.getStatusCode();
            return code == HttpURLConnection.HTTP_BAD_GATEWAY
                    || code == HttpURLConnection.HTTP_UNAVAILABLE
                    || code == HttpURLConnection.HTTP_GATEWAY_TIMEOUT;
        }
        return false;
    }

    /**
     * Mode offline/sampel hanya dipakai jika server API benar-benar tidak dapat dijangkau
     * (mis. ConnectException / timeout / 502-504), bukan saat endpoint mengembalikan 404 atau error lain.
     */
    public static boolean canUseSampleData(Throwable error) {
        return isServiceUnavailable(error);
    }

    /** Endpoint belum diimplementasikan di application tier (HTTP 404). */
    public static boolean isEndpointMissing(Throwable error) {
        return error instanceof ApiException apiError
                && apiError.getStatusCode() == HttpURLConnection.HTTP_NOT_FOUND;
    }

    public static String describe(Throwable error) {
        if (error instanceof ApiException apiError) {
            return apiError.getStatusCode() > 0
                    ? "Server menolak permintaan (HTTP " + apiError.getStatusCode() + "): " + apiError.getMessage()
                    : apiError.getMessage();
        }
        if (error instanceof ConnectException) {
            return "Server API tidak dapat dihubungi. Pastikan server PHP berjalan di "
                    + ApiClient.getInstance().getBaseUrl();
        }
        if (error instanceof SocketTimeoutException) {
            return "Koneksi ke server melebihi batas waktu. Coba lagi beberapa saat.";
        }
        if (error instanceof UnknownHostException) {
            return "Alamat server tidak dikenal: " + error.getMessage();
        }
        if (error instanceof IOException) {
            return "Gangguan jaringan: " + error.getMessage();
        }
        if (error instanceof JsonParseException) {
            return "Format data dari server tidak valid: " + error.getMessage();
        }
        if (error instanceof InterruptedException) {
            return "Proses dibatalkan.";
        }
        return "Kesalahan tidak terduga: " + error.getMessage();
    }
}
