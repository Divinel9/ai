package dev.aicompanion.mod.voice;

public final class NormalVoiceLimiter {
    static final int NORMAL_MAX_CHARS = 72;

    private NormalVoiceLimiter() {
    }

    public static String limitForNormal(String text) {
        String normalized = text == null ? "" : text.trim();
        return normalized.length() <= NORMAL_MAX_CHARS ? normalized : normalized.substring(0, NORMAL_MAX_CHARS).trim();
    }

    public static boolean shouldTrim(String text) {
        return text != null && text.trim().length() > NORMAL_MAX_CHARS;
    }
}
