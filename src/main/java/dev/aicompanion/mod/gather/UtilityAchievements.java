package dev.aicompanion.mod.gather;

import java.util.Map;

final class UtilityAchievements {
    static final int ACHIEVEMENT_FIRST_ENCHANT = 1;
    static final int ORGANIZER_1000_THRESHOLD = 1000;

    boolean checkAchievement(String achievementId, Map<String, Integer> stats) {
        Map<String, Integer> safeStats = stats == null ? Map.of() : stats;
        String normalized = achievementId == null ? "" : achievementId.toLowerCase(java.util.Locale.ROOT);
        if ("first_enchant".equals(normalized)) {
            return safeStats.getOrDefault("enchants", 0) >= ACHIEVEMENT_FIRST_ENCHANT;
        }
        if ("organizer_10".equals(normalized)) {
            return safeStats.getOrDefault("organized", 0) >= 10;
        }
        if ("organizer_1000".equals(normalized)) {
            return safeStats.getOrDefault("organized", 0) >= ORGANIZER_1000_THRESHOLD;
        }
        return false;
    }

    String emitCode(String achievementId, boolean unlocked) {
        String normalizedId = achievementId == null ? "unknown" : achievementId.toLowerCase(java.util.Locale.ROOT);
        return "utility:achievement:id=" + normalizedId + ":unlocked=" + unlocked;
    }

    String emitCode(String achievementId, boolean unlocked, String context, int failureCount) {
        String normalizedId = achievementId == null ? "unknown" : achievementId.toLowerCase(java.util.Locale.ROOT);
        String normalizedContext = context == null || context.isBlank() ? "utility" : context.toLowerCase(java.util.Locale.ROOT);
        return "utility:achievement:id=" + normalizedId
            + ":unlocked=" + unlocked
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + achievementMode(unlocked, normalizedContext)
            + ":focus=" + achievementFocus(normalizedContext);
    }

    private String achievementMode(boolean unlocked, String context) {
        if (containsAny(context, "critical", "unsafe", "danger")) {
            return "hold";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "recover";
        }
        return unlocked ? "record" : "progress";
    }

    private String achievementFocus(String context) {
        if (containsAny(context, "repair", "enchant")) {
            return "maintenance";
        }
        if (containsAny(context, "night", "sleep", "bed")) {
            return "sleep";
        }
        return "progress";
    }

    private boolean containsAny(String value, String... needles) {
        if (value == null || value.isBlank() || needles == null || needles.length == 0) {
            return false;
        }
        for (String needle : needles) {
            if (needle != null && !needle.isBlank() && value.contains(needle)) {
                return true;
            }
        }
        return false;
    }
}
