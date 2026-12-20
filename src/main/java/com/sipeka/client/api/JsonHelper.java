package com.sipeka.client.api;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;

import java.math.BigDecimal;

/**
 * Helper parsing JsonObject/JsonElement agar aman terhadap variasi tipe MySQL/PHP
 * (mis. boolean sebagai 1/"1"/true, angka sebagai string "150000.00", atau null).
 */
public final class JsonHelper {

    private JsonHelper() {
        // Utility class
    }

    public static JsonArray asArray(JsonElement element) {
        return element != null && element.isJsonArray() ? element.getAsJsonArray() : new JsonArray();
    }

    public static JsonObject asObject(JsonElement element) {
        return element != null && element.isJsonObject() ? element.getAsJsonObject() : new JsonObject();
    }

    public static JsonArray arrayProp(JsonObject obj, String key) {
        if (obj == null || !obj.has(key)) {
            return new JsonArray();
        }
        return asArray(obj.get(key));
    }

    public static String str(JsonObject obj, String key) {
        return str(obj, key, "-");
    }

    public static String str(JsonObject obj, String key, String fallback) {
        if (obj == null || !obj.has(key) || obj.get(key).isJsonNull()) {
            return fallback;
        }
        JsonElement el = obj.get(key);
        return el.isJsonPrimitive() ? el.getAsString() : fallback;
    }

    public static int intVal(JsonObject obj, String key) {
        return intVal(obj, key, 0);
    }

    public static int intVal(JsonObject obj, String key, int fallback) {
        BigDecimal dec = decimalVal(obj, key, null);
        return dec != null ? dec.intValue() : fallback;
    }

    public static double doubleVal(JsonObject obj, String key) {
        return doubleVal(obj, key, 0.0);
    }

    public static double doubleVal(JsonObject obj, String key, double fallback) {
        BigDecimal dec = decimalVal(obj, key, null);
        return dec != null ? dec.doubleValue() : fallback;
    }

    public static BigDecimal decimalVal(JsonObject obj, String key) {
        return decimalVal(obj, key, BigDecimal.ZERO);
    }

    public static BigDecimal decimalVal(JsonObject obj, String key, BigDecimal fallback) {
        if (obj == null || !obj.has(key) || obj.get(key).isJsonNull()) {
            return fallback;
        }
        JsonElement el = obj.get(key);
        if (!el.isJsonPrimitive()) {
            return fallback;
        }
        JsonPrimitive prim = el.getAsJsonPrimitive();
        if (prim.isBoolean()) {
            return prim.getAsBoolean() ? BigDecimal.ONE : BigDecimal.ZERO;
        }
        String raw = prim.getAsString().trim();
        if (raw.isEmpty()) {
            return fallback;
        }
        try {
            return new BigDecimal(raw);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    public static boolean boolVal(JsonObject obj, String key, boolean fallback) {
        if (obj == null || !obj.has(key) || obj.get(key).isJsonNull()) {
            return fallback;
        }
        JsonElement el = obj.get(key);
        if (!el.isJsonPrimitive()) {
            return fallback;
        }
        JsonPrimitive prim = el.getAsJsonPrimitive();
        if (prim.isBoolean()) {
            return prim.getAsBoolean();
        }
        if (prim.isNumber()) {
            return prim.getAsDouble() != 0;
        }
        String text = prim.getAsString().trim();
        if (text.isEmpty()) {
            return fallback;
        }
        return "true".equalsIgnoreCase(text)
                || "1".equals(text)
                || "yes".equalsIgnoreCase(text)
                || "aktif".equalsIgnoreCase(text);
    }
}
