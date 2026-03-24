package dev.aicompanion.mod.voice;

public final class NormalVoiceLimiter {
    static final int NORMAL_MAX_CHARS = 72;

    private NormalVoiceLimiter() {
    }

    public static String limitForNormal(String text) {
        String normalized = text == null ? "" : text.trim().replaceAll("\\s+", " ");
        if (normalized.length() <= NORMAL_MAX_CHARS) {
            return normalized;
        }
        int sentenceEnd = findSentenceBoundary(normalized);
        if (sentenceEnd > 0) {
            return normalized.substring(0, sentenceEnd).trim();
        }
        int whitespace = normalized.lastIndexOf(' ', NORMAL_MAX_CHARS);
        if (whitespace > 0) {
            return normalized.substring(0, whitespace).trim();
        }
        return normalized.substring(0, NORMAL_MAX_CHARS).trim();
    }

    public static boolean shouldTrim(String text) {
        return text != null && text.trim().length() > NORMAL_MAX_CHARS;
    }

    private static int findSentenceBoundary(String text) {
        int upperBound = Math.min(text.length(), NORMAL_MAX_CHARS);
        for (int i = 0; i < upperBound; i++) {
            char current = text.charAt(i);
            if (current == '.' || current == '!' || current == '?' || current == '\u3002' || current == '\uff01' || current == '\uff1f') {
                return i + 1;
            }
        }
        return -1;
    }
}
