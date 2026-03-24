package dev.aicompanion.mod.voice;

public final class VoiceLengthLimiter {
    static final int COMBAT_MAX_CHARS = 20;
    static final int NORMAL_MAX_CHARS = 72;

    public int getMaxChars(boolean inCombat) {
        return inCombat ? COMBAT_MAX_CHARS : NORMAL_MAX_CHARS;
    }

    public String limit(String text, boolean inCombat) {
        String normalized = text == null ? "" : text.trim();
        int maxChars = getMaxChars(inCombat);
        return normalized.length() <= maxChars ? normalized : normalized.substring(0, maxChars).trim();
    }
}
