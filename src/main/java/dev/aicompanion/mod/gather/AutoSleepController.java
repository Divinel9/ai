package dev.aicompanion.mod.gather;

final class AutoSleepController {
    static final double FATIGUE_SLEEP_THRESHOLD = 0.5D;

    boolean shouldSleep(boolean isNight, boolean hasBed, double fatigue) {
        return isNight && hasBed && fatigue >= FATIGUE_SLEEP_THRESHOLD;
    }

    String emitCode() {
        return "utility:auto_sleep:ready";
    }

    String emitCode(boolean ready, String context, int failureCount) {
        String normalizedContext = context == null || context.isBlank() ? "utility" : context.toLowerCase(java.util.Locale.ROOT);
        return "utility:auto_sleep:ready=" + ready
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + sleepMode(ready, normalizedContext)
            + ":focus=" + sleepFocus(normalizedContext);
    }

    private String sleepMode(boolean ready, String context) {
        if (containsAny(context, "critical", "unsafe", "danger")) {
            return "guarded";
        }
        if (containsAny(context, "failure", "failed", "error", "missing", "no_target")) {
            return "recover";
        }
        return ready ? "sleep" : "wait";
    }

    private String sleepFocus(String context) {
        if (containsAny(context, "night", "sleep", "phantom", "bed")) {
            return "sleep";
        }
        return "rest";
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
