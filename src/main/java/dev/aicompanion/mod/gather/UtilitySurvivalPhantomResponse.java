package dev.aicompanion.mod.gather;

final class UtilitySurvivalPhantomResponse {
    static final long PHANTOM_SPAWN_THRESHOLD_TICKS = 72000L;

    String respondToPhantom(int phantomCount, long lastSleepTick, long currentTick) {
        int safePhantomCount = Math.max(0, phantomCount);
        long awake = Math.max(0L, currentTick - lastSleepTick);
        String action = awake >= PHANTOM_SPAWN_THRESHOLD_TICKS || safePhantomCount > 0 ? "sleep_or_cover" : "monitor";
        return "survival:phantom:count=" + safePhantomCount
            + ":awake=" + awake
            + ":action=" + action;
    }

    String respondToPhantom(int phantomCount, long lastSleepTick, long currentTick, String context, int failureCount) {
        int safePhantomCount = Math.max(0, phantomCount);
        long awake = Math.max(0L, currentTick - lastSleepTick);
        String action = awake >= PHANTOM_SPAWN_THRESHOLD_TICKS || safePhantomCount > 0 ? "sleep_or_cover" : "monitor";
        String normalizedContext = normalize(context);
        return "survival:phantom:count=" + safePhantomCount
            + ":awake=" + awake
            + ":action=" + action
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + phantomMode(action, normalizedContext)
            + ":focus=" + phantomFocus(normalizedContext);
    }

    private String phantomMode(String action, String context) {
        if (containsAny(context, "critical", "unsafe", "danger")) {
            return "urgent";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "recover";
        }
        return "sleep_or_cover".equals(action) ? "cover" : "monitor";
    }

    private String phantomFocus(String context) {
        if (containsAny(context, "night", "sleep", "bed", "phantom")) {
            return "sleep";
        }
        return "phantom";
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

    private String normalize(String value) {
        return value == null || value.isBlank() ? "survival" : value.toLowerCase(java.util.Locale.ROOT);
    }
}
