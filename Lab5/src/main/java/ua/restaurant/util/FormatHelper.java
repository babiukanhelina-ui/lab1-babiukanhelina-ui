package ua.restaurant.util;

import java.util.Locale;

/** Package-private text normalization and formatting helpers. */
final class FormatHelper {

    private FormatHelper() {
        // Utility class.
    }

    static String normalizeText(String value) {
        return value.trim().replaceAll("\\s+", " ");
    }

    static String normalizeUpper(String value) {
        return normalizeText(value).toUpperCase(Locale.ROOT);
    }

    static String normalizeEmail(String value) {
        return normalizeText(value).toLowerCase(Locale.ROOT);
    }

    static String normalizePhone(String value) {
        return normalizeText(value).replaceAll("[\\s()\\-]", "");
    }

    static String capitalizeWords(String value) {
        String normalized = normalizeText(value).toLowerCase(Locale.ROOT);
        StringBuilder result = new StringBuilder(normalized.length());
        boolean capitalizeNext = true;

        for (int offset = 0; offset < normalized.length();) {
            int codePoint = normalized.codePointAt(offset);
            if (Character.isWhitespace(codePoint)) {
                result.appendCodePoint(codePoint);
                capitalizeNext = true;
            } else if (capitalizeNext) {
                result.appendCodePoint(Character.toUpperCase(codePoint));
                capitalizeNext = false;
            } else {
                result.appendCodePoint(codePoint);
            }
            offset += Character.charCount(codePoint);
        }
        return result.toString();
    }

    static String formatMoney(double amount) {
        return String.format(Locale.US, "%.2f", amount);
    }
}
