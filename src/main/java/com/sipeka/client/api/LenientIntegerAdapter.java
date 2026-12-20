package com.sipeka.client.api;

import com.google.gson.JsonParseException;
import com.google.gson.TypeAdapter;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import com.google.gson.stream.JsonWriter;

import java.io.IOException;
import java.math.BigDecimal;

/**
 * Adapter Integer yang toleran terhadap respons PHP/MySQL:
 * menerima angka JSON (1), string angka ("1" atau "1.00"), atau string kosong/null.
 */
public class LenientIntegerAdapter extends TypeAdapter<Integer> {
    private final boolean primitive;

    public LenientIntegerAdapter(boolean primitive) {
        this.primitive = primitive;
    }

    @Override
    public void write(JsonWriter out, Integer value) throws IOException {
        if (value == null) {
            out.nullValue();
        } else {
            out.value(value);
        }
    }

    @Override
    public Integer read(JsonReader in) throws IOException {
        JsonToken token = in.peek();
        switch (token) {
            case NULL:
                in.nextNull();
                return primitive ? 0 : null;
            case BOOLEAN:
                return in.nextBoolean() ? 1 : 0;
            case NUMBER:
            case STRING:
                String raw = in.nextString().trim();
                if (raw.isEmpty()) {
                    return primitive ? 0 : null;
                }
                try {
                    return new BigDecimal(raw).intValue();
                } catch (NumberFormatException e) {
                    throw new JsonParseException("Nilai integer tidak valid: " + raw, e);
                }
            default:
                throw new JsonParseException("Nilai integer tidak valid: " + token);
        }
    }
}
