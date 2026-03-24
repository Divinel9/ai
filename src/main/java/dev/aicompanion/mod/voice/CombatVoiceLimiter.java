package dev.aicompanion.mod.voice;

public final class CombatVoiceLimiter {
    static final int COMBAT_MAX_CHARS = 20;

    private CombatVoiceLimiter() {
    }

    public static String limitForCombat(String text) {
        String normalized = text == null ? "" : text.trim();
        return normalized.length() <= COMBAT_MAX_CHARS ? normalized : normalized.substring(0, COMBAT_MAX_CHARS).trim();
    }

    public static boolean isInCombatContext(TtsPriorityContext context) {
        return context == TtsPriorityContext.COMBAT;
    }

    public static boolean shouldTrim(String text) {
        return text != null && text.trim().length() > COMBAT_MAX_CHARS;
    }
}
