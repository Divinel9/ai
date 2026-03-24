package dev.aicompanion.mod.entity;

import java.util.Locale;

public final class StatusCodeTranslator {
    private static final String KEY_PREFIX = "companion.status.";

    private StatusCodeTranslator() {}

    public static String toTranslationKey(String statusCode) {
        if (statusCode == null || statusCode.isEmpty()) return KEY_PREFIX + "unknown";
        String normalized = statusCode.toLowerCase(Locale.ROOT)
            .replace(':', '.').replace('|', '.').replace('%', 'p');
        return KEY_PREFIX + normalized;
    }

    public static String emotionKey(String emotionCode) {
        if (emotionCode == null) return KEY_PREFIX + "emotion.unknown";
        return KEY_PREFIX + "emotion." + emotionCode.replace("emotion:", "").toLowerCase(Locale.ROOT);
    }

    public static String personalityKey(String personalityCode) {
        if (personalityCode == null) return KEY_PREFIX + "personality.unknown";
        return KEY_PREFIX + "personality." + personalityCode.replace("personality:", "").toLowerCase(Locale.ROOT);
    }

    public static String toChatMessage(String statusCode) {
        return "[Companion] " + statusCode;
    }
}
