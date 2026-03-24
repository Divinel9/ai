package dev.aicompanion.mod.gather;

import java.util.Locale;

final class NightRoutineController {
    String planNightActivity(boolean hasBed, boolean isNight, int hostileCount) {
        if (!isNight) {
            return "continue";
        }
        if (hostileCount > 0) {
            return "guard";
        }
        if (hasBed) {
            return "sleep";
        }
        return "indoor_work";
    }

    boolean shouldSleep(boolean hasBed, double fatigueLevel) {
        return hasBed && fatigueLevel >= 0.5D;
    }

    String emitCode(String action) {
        String normalizedAction = action == null || action.isBlank() ? "continue" : action.toLowerCase(java.util.Locale.ROOT);
        return "utility:night_plan:action=" + normalizedAction;
    }

    String emitCode(String action, String context, int failureCount) {
        String normalizedAction = action == null || action.isBlank() ? "continue" : action.toLowerCase(Locale.ROOT);
        String normalizedContext = context == null || context.isBlank() ? "utility" : context.toLowerCase(Locale.ROOT);
        return "utility:night_plan:action=" + normalizedAction
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + nightMode(normalizedAction, normalizedContext)
            + ":focus=" + nightFocus(normalizedContext);
    }

    private String nightMode(String action, String context) {
        if (containsAny(context, "critical", "unsafe", "danger")) {
            return "guard";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "recover";
        }
        if ("sleep".equals(action)) {
            return "sleep";
        }
        if ("guard".equals(action)) {
            return "guard";
        }
        return "routine";
    }

    private String nightFocus(String context) {
        if (containsAny(context, "night", "sleep", "phantom", "bed")) {
            return "sleep";
        }
        if (containsAny(context, "unsafe", "danger", "hostile")) {
            return "safety";
        }
        return "routine";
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
