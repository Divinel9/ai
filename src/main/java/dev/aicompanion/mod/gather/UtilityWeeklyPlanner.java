package dev.aicompanion.mod.gather;

import java.util.Locale;
import java.util.Map;

final class UtilityWeeklyPlanner {
    private static final String[] WEEKLY_FOCUS = {
        "mining", "building", "farming", "trading", "exploring", "maintenance", "rest"
    };

    String focusForDay(int dayIndex) {
        int normalized = Math.floorMod(dayIndex - 1, WEEKLY_FOCUS.length);
        return WEEKLY_FOCUS[normalized];
    }

    String plan(int dayOfWeek, Map<String, Integer> resourceStock, Map<String, Integer> needs) {
        String baseTask = getTodayTask(dayOfWeek);
        if (needs != null && needs.getOrDefault("food", 0) > (resourceStock == null ? 0 : resourceStock.getOrDefault("food", 0))) {
            return "farming";
        }
        return baseTask;
    }

    String getTodayTask(int day) {
        int normalizedDay = Math.floorMod(day - 1, 7) + 1;
        if (normalizedDay <= 2) {
            return "gathering";
        }
        if (normalizedDay <= 4) {
            return "building";
        }
        if (normalizedDay <= 6) {
            return "exploring";
        }
        return "organizing";
    }

    String adjustPlan(String urgentTask) {
        return urgentTask == null || urgentTask.isBlank() ? "maintenance" : urgentTask;
    }

    String emitCode(int dayIndex, String focus) {
        String normalizedFocus = focus == null || focus.isBlank() ? "maintenance" : focus.toLowerCase(java.util.Locale.ROOT);
        return "survival:weekly_plan:day=" + Math.max(1, dayIndex) + ":focus=" + normalizedFocus;
    }

    String emitCode(int dayIndex, String focus, String context, int failureCount) {
        String normalizedFocus = focus == null || focus.isBlank() ? "maintenance" : focus.toLowerCase(Locale.ROOT);
        String normalizedContext = normalize(context);
        return "survival:weekly_plan:day=" + Math.max(1, dayIndex)
            + ":focus=" + normalizedFocus
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + weeklyMode(normalizedContext, normalizedFocus)
            + ":target=" + weeklyTarget(normalizedContext, normalizedFocus);
    }

    private String weeklyMode(String context, String focus) {
        if (containsAny(context, "critical", "unsafe", "danger")) {
            return "stabilize";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "recover";
        }
        if ("rest".equals(focus) || "maintenance".equals(focus)) {
            return "maintain";
        }
        return "plan";
    }

    private String weeklyTarget(String context, String focus) {
        if (containsAny(context, "night", "sleep", "bed")) {
            return "base";
        }
        if (containsAny(context, "food", "hunger", "brew")) {
            return "supplies";
        }
        return focus;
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
        return value == null || value.isBlank() ? "survival" : value.toLowerCase(Locale.ROOT);
    }
}
