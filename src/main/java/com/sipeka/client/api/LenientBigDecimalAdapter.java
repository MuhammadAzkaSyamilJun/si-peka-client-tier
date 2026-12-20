package com.sipeka.client.api;

import com.google.gson.JsonParseException;
import com.google.gson.TypeAdapter;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import com.google.gson.stream.JsonWriter;

import java.io.IOException;
import java.math.BigDecimal;

/**
 * Adapter BigDecimal yang toleran terhadap respons PHP/MySQL:
 * menerima angka JSON (150000), string desimal ("150000.00"), atau string kosong/null.
 */
public class LenientBigDecimalAdapter extends TypeAdapter<BigDecimal> {

    @Override
    public void write(JsonWriter out, BigDecimal value) throws IOException {
        if (value == null) {
            out.nullValue();
        } else {
            out.value(value);
        }
    }

    @Override
    public BigDecimal read(JsonReader in) throws IOException {
        JsonToken token = in.peek();
        switch (token) {
            case NULL:
                in.nextNull();
                return null;
            case NUMBER:
            case STRING:
                String raw = in.nextString().trim();
                if (raw.isEmpty()) {
                    return BigDecimal.ZERO;
                }
                try {
                    return new BigDecimal(raw);
                } catch (NumberFormatException e) {
                    throw new JsonParseException("Nilai BigDecimal tidak valid: " + raw, e);
                }
            default:
                throw new JsonParseException("Nilai BigDecimal tidak valid: " + token);
        }
    }
}
