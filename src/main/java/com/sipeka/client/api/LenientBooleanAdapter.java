package com.sipeka.client.api;

import com.google.gson.JsonParseException;
import com.google.gson.TypeAdapter;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import com.google.gson.stream.JsonWriter;

import java.io.IOException;

/**
 * PHP/MySQL sering mengirim boolean sebagai 1/0 atau "1"/"TRUE".
 * Adapter ini membuat Gson menerima semua variasi tersebut.
 */
public class LenientBooleanAdapter extends TypeAdapter<Boolean> {
    private final boolean primitive;

    public LenientBooleanAdapter() {
        this(false);
    }

    public LenientBooleanAdapter(boolean primitive) {
        this.primitive = primitive;
    }

    @Override
    public void write(JsonWriter out, Boolean value) throws IOException {
        if (value == null) {
            out.nullValue();
        } else {
            out.value(value);
        }
    }

    @Override
    public Boolean read(JsonReader in) throws IOException {
        JsonToken token = in.peek();
        switch (token) {
            case NULL:
                in.nextNull();
                return primitive ? Boolean.FALSE : null;
            case BOOLEAN:
                return in.nextBoolean();
            case NUMBER:
                return in.nextDouble() != 0;
            case STRING:
                String text = in.nextString().trim();
                if (text.isEmpty()) {
                    return primitive ? Boolean.FALSE : null;
                }
                return "true".equalsIgnoreCase(text)
                        || "1".equals(text)
                        || "yes".equalsIgnoreCase(text)
                        || "aktif".equalsIgnoreCase(text);
            default:
                throw new JsonParseException("Nilai boolean tidak valid: " + token);
        }
    }
}
