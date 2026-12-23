package com.noctolisium.noctostarsiege.winter.util;

public final class WinterEntityHelper {
    private WinterEntityHelper() {
    }

    public static String sanitizeText(String input, int maxLength, String fallback) {
        String defaultValue = fallback == null ? "" : fallback;
        if (input == null) {
            return defaultValue;
        } else {
            String cleaned = input.replace('\r', ' ').replace('\n', ' ').replace('\t', ' ').trim();
            if (cleaned.isEmpty()) {
                return defaultValue;
            } else {
                return maxLength > 0 && cleaned.length() > maxLength ? cleaned.substring(0, maxLength) : cleaned;
            }
        }
    }
}
