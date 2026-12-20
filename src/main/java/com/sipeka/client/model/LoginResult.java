package com.sipeka.client.model;

/**
 * Hasil autentikasi: user yang login, token API, flag akses kas, dan penanda mode offline.
 */
public record LoginResult(User user, String token, boolean aksesKas, boolean offline) {
}
