package com.sipeka.client.service;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.sipeka.client.api.ApiClient;
import com.sipeka.client.api.ApiException;
import com.sipeka.client.model.LoginResult;
import com.sipeka.client.model.User;

import java.io.IOException;
import java.util.Optional;

/**
 * SRP: proses autentikasi ke endpoint POST /api/auth/login.
 * <p>
 * Format respons yang didukung (setelah envelope "data" di-unwrap):
 * <pre>
 *   { "token": "...", "user": { "id_user": 1, ..., "akses_kas": true } }
 *   atau datar: { "id_user": 1, "username": "...", "nama_role": "...", "akses_kas": 1, "token": "..." }
 * </pre>
 */
public class AuthService {
    private static final String LOGIN_ENDPOINT = "/auth/login";

    private final ApiClient client;

    public AuthService() {
        this(ApiClient.getInstance());
    }

    public AuthService(ApiClient client) {
        this.client = client;
    }

    public LoginResult login(String username, char[] password) throws IOException, ApiException {
        JsonObject body = new JsonObject();
        body.addProperty("username", username);
        body.addProperty("password", new String(password));

        JsonElement data = client.post(LOGIN_ENDPOINT, body);
        if (data == null || !data.isJsonObject()) {
            throw new ApiException(0, "Format respons login dari server tidak dikenali.");
        }
        JsonObject object = data.getAsJsonObject();
        Gson gson = client.getGson();

        JsonElement userJson = object.has("user") ? object.get("user") : object;
        User user = gson.fromJson(userJson, User.class);
        if (user == null || user.getUsername() == null) {
            throw new ApiException(0, "Data user tidak ditemukan pada respons login.");
        }

        Boolean flag = object.has("akses_kas")
                ? gson.fromJson(object.get("akses_kas"), Boolean.class)
                : user.getAksesKas();
        boolean aksesKas = Boolean.TRUE.equals(flag);
        user.setAksesKas(aksesKas);

        return new LoginResult(user, readOptionalString(object, "token"), aksesKas, false);
    }

    /** Login demo saat server API belum aktif (hanya untuk presentasi/screenshot). */
    public Optional<LoginResult> loginOffline(String username, char[] password) {
        return SampleData.authenticateDemo(username, password);
    }

    private static String readOptionalString(JsonObject object, String key) {
        JsonElement value = object.get(key);
        return value != null && value.isJsonPrimitive() ? value.getAsString() : null;
    }
}
