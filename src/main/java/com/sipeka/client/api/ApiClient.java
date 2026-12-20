package com.sipeka.client.api;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.sipeka.client.util.Session;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.lang.reflect.Type;
import java.math.BigDecimal;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/**
 * SRP: satu-satunya kelas yang mengetahui cara berkomunikasi HTTP + JSON dengan PHP REST API.
 * <p>
 * Semua method bersifat blocking, sehingga WAJIB dipanggil dari background thread
 * (lihat {@link com.sipeka.client.worker.ApiWorker}), bukan dari EDT.
 * <p>
 * Respons berbentuk envelope {"status": "...", "message": "...", "data": ...} akan otomatis
 * di-unwrap sehingga pemanggil hanya menerima isi "data".
 */
public final class ApiClient {
    public static final String BASE_URL = "http://localhost:8000/api";
    public static final String DEFAULT_BASE_URL = BASE_URL;

    private static final int CONNECT_TIMEOUT_MS = 4_000;
    private static final int READ_TIMEOUT_MS = 10_000;
    private static final String CONTENT_TYPE_JSON = "application/json; charset=UTF-8";
    private static final ApiClient INSTANCE =
            new ApiClient(System.getProperty("sipeka.api.url", BASE_URL));

    private final String baseUrl;
    private final Gson gson;

    private ApiClient(String baseUrl) {
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.gson = new GsonBuilder()
                .registerTypeAdapter(Boolean.class, new LenientBooleanAdapter(false))
                .registerTypeAdapter(boolean.class, new LenientBooleanAdapter(true))
                .registerTypeAdapter(Integer.class, new LenientIntegerAdapter(false))
                .registerTypeAdapter(int.class, new LenientIntegerAdapter(true))
                .registerTypeAdapter(BigDecimal.class, new LenientBigDecimalAdapter())
                .create();
    }

    public static ApiClient getInstance() {
        return INSTANCE;
    }

    // ===== Operasi HTTP =====

    public JsonElement get(String path) throws IOException, ApiException {
        return send("GET", path, null);
    }

    public <T> T get(String path, Type type) throws IOException, ApiException {
        return gson.fromJson(get(path), type);
    }

    public JsonElement post(String path, Object body) throws IOException, ApiException {
        return send("POST", path, body);
    }

    public JsonElement put(String path, Object body) throws IOException, ApiException {
        return send("PUT", path, body);
    }

    public JsonElement delete(String path) throws IOException, ApiException {
        return send("DELETE", path, null);
    }

    // ===== Implementasi internal =====

    private JsonElement send(String method, String path, Object body) throws IOException, ApiException {
        HttpURLConnection connection = openConnection(method, path);
        try {
            if (body != null) {
                writeBody(connection, body);
            }
            int status = connection.getResponseCode();
            return unwrap(status, readBody(connection, status));
        } catch (IOException | ApiException | RuntimeException e) {
            System.err.println("[ApiClient] " + method + " " + baseUrl + path + " gagal: " + e.getMessage());
            e.printStackTrace();
            throw e;
        } finally {
            connection.disconnect();
        }
    }

    private HttpURLConnection openConnection(String method, String path) throws IOException {
        URL url;
        try {
            url = URI.create(baseUrl + path).toURL();
        } catch (IllegalArgumentException e) {
            System.err.println("[ApiClient] URL API tidak valid: " + baseUrl + path);
            e.printStackTrace();
            throw new IOException("URL API tidak valid: " + baseUrl + path, e);
        }
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();
        connection.setRequestMethod(method);
        connection.setConnectTimeout(CONNECT_TIMEOUT_MS);
        connection.setReadTimeout(READ_TIMEOUT_MS);
        connection.setRequestProperty("Accept", "application/json");
        String token = Session.getToken();
        if (token != null && !token.isBlank()) {
            connection.setRequestProperty("Authorization", "Bearer " + token);
        }
        if (Session.hasAksesKas()) {
            connection.setRequestProperty("X-Akses-Kas", "true");
        }
        return connection;
    }

    private void writeBody(HttpURLConnection connection, Object body) throws IOException {
        byte[] payload = gson.toJson(body).getBytes(StandardCharsets.UTF_8);
        connection.setDoOutput(true);
        connection.setRequestProperty("Content-Type", CONTENT_TYPE_JSON);
        try (OutputStream out = connection.getOutputStream()) {
            out.write(payload);
        }
    }

    private String readBody(HttpURLConnection connection, int status) throws IOException {
        InputStream stream = status >= HttpURLConnection.HTTP_BAD_REQUEST
                ? connection.getErrorStream()
                : connection.getInputStream();
        if (stream == null) {
            return "";
        }
        try (InputStream in = stream) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private JsonElement unwrap(int status, String raw) throws ApiException {
        boolean httpError = status >= HttpURLConnection.HTTP_BAD_REQUEST;
        JsonElement root = parseJson(raw, status, httpError);

        if (httpError) {
            throw new ApiException(status, extractMessage(root, "Permintaan gagal diproses server."));
        }
        if (root.isJsonObject()) {
            JsonObject object = root.getAsJsonObject();
            if (isFailureEnvelope(object)) {
                throw new ApiException(status, extractMessage(object, "Server melaporkan kegagalan."));
            }
            if (object.has("data")) {
                return object.get("data");
            }
        }
        return root;
    }

    private JsonElement parseJson(String raw, int status, boolean httpError) throws ApiException {
        if (raw == null || raw.isBlank()) {
            return JsonNull.INSTANCE;
        }
        try {
            return JsonParser.parseString(raw);
        } catch (JsonParseException e) {
            System.err.println("[ApiClient] Gagal parse JSON (HTTP " + status + "), raw response: " + raw);
            e.printStackTrace();
            if (httpError) {
                return JsonNull.INSTANCE; // Halaman error HTML dari server: cukup pakai status code
            }
            throw new ApiException(status, "Respons server bukan JSON yang valid: " + e.getMessage());
        }
    }

    private static boolean isFailureEnvelope(JsonObject object) {
        if (object.has("success") && object.get("success").isJsonPrimitive()) {
            return !isTruthy(object.getAsJsonPrimitive("success"));
        }
        if (object.has("status") && object.get("status").isJsonPrimitive()) {
            JsonPrimitive status = object.getAsJsonPrimitive("status");
            if (status.isBoolean()) {
                return !status.getAsBoolean();
            }
            String text = status.getAsString();
            return "error".equalsIgnoreCase(text) || "fail".equalsIgnoreCase(text) || "failed".equalsIgnoreCase(text);
        }
        return false;
    }

    private static boolean isTruthy(JsonPrimitive value) {
        if (value.isBoolean()) {
            return value.getAsBoolean();
        }
        String text = value.getAsString();
        return "true".equalsIgnoreCase(text) || "1".equals(text);
    }

    private static String extractMessage(JsonElement root, String fallback) {
        if (root != null && root.isJsonObject()) {
            JsonObject object = root.getAsJsonObject();
            for (String key : new String[]{"message", "error", "msg"}) {
                if (object.has(key) && object.get(key).isJsonPrimitive()) {
                    return object.get(key).getAsString();
                }
            }
        }
        return fallback;
    }

    // ===== Getter =====

    public String getBaseUrl() {
        return baseUrl;
    }

    public Gson getGson() {
        return gson;
    }
}
