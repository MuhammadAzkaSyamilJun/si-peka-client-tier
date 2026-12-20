package com.sipeka.client.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

/**
 * SRP: format & parsing nominal Rupiah. DecimalFormat tidak thread-safe,
 * sehingga dibuat baru pada setiap pemanggilan.
 */
public final class CurrencyFormat {
    private static final Locale LOCALE_ID = Locale.forLanguageTag("id-ID");
    private static final String PATTERN = "#,##0";

    private CurrencyFormat() {
        // Utility class
    }

    /** Contoh: 150000 -> "Rp 150.000". */
    public static String format(BigDecimal value) {
        return value == null ? "-" : "Rp " + formatPlain(value);
    }

    /** Contoh: 150000.00 -> "150.000" (untuk ditampilkan di field input). */
    public static String formatPlain(BigDecimal value) {
        if (value == null) {
            return "";
        }
        DecimalFormat formatter = new DecimalFormat(PATTERN, DecimalFormatSymbols.getInstance(LOCALE_ID));
        return formatter.format(value.setScale(0, RoundingMode.HALF_UP));
    }

    /** Mengambil digit saja: "Rp 150.000" -> 150000. */
    public static BigDecimal parse(String text, String label) throws ValidationException {
        String digits = text == null ? "" : text.replaceAll("[^0-9]", "");
        if (digits.isEmpty()) {
            throw new ValidationException(label + " wajib diisi dengan angka.");
        }
        return new BigDecimal(digits);
    }
}
