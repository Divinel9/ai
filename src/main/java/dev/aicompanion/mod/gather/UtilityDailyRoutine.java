package dev.aicompanion.mod.gather;

import java.util.List;
import java.util.Locale;

final class UtilityDailyRoutine {
    static final int DAILY_ROUTINE_TASKS = 5;
    static final int MORNING_TICK = 0;
    static final int FORENOON_TICK = 3000;
    static final int AFTERNOON_TICK = 6000;
    static final int EVENING_TICK = 10000;
    static final int NIGHT_TICK = 13000;

    String phase(long timeOfDay) {
        long normalized = Math.floorMod(timeOfDay, 24000L);
        if (normalized < FORENOON_TICK) {
            return "wake";
        }
        if (normalized < AFTERNOON_TICK) {
            return "breakfast";
        }
        if (normalized < EVENING_TICK) {
            return "work";
        }
        if (normalized < NIGHT_TICK) {
            return "supper";
        }
        if (normalized < 22000L) {
            return "prepare_sleep";
        }
        return "sleep";
    }

    java.util.List<String> tasksForPhase(String phase) {
        String normalized = phase == null ? "work" : phase;
        return switch (normalized) {
            case "wake" -> java.util.List.of("organize", "repair");
            case "breakfast" -> java.util.List.of("eat", "stock_food");
            case "work" -> java.util.List.of("farm", "trade", "craft");
            case "supper" -> java.util.List.of("return", "smelt");
            case "prepare_sleep" -> java.util.List.of("repair", "bed_check");
            default -> java.util.List.of("sleep");
        };
    }

    String emitCode(String phase, long timeOfDay) {
        String normalizedPhase = phase == null || phase.isBlank() ? "work" : phase.toLowerCase(java.util.Locale.ROOT);
        return "survival:routine:phase=" + normalizedPhase + ":time=" + Math.max(0L, timeOfDay);
    }

    String emitCode(String phase, long timeOfDay, String context, int failureCount) {
        String normalizedPhase = phase == null || phase.isBlank() ? "work" : phase.toLowerCase(Locale.ROOT);
        String normalizedContext = normalize(context);
        return "survival:routine:phase=" + normalizedPhase
            + ":time=" + Math.max(0L, timeOfDay)
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + routineMode(normalizedContext, normalizedPhase)
            + ":focus=" + routineFocus(normalizedContext, normalizedPhase);
    }

    String generateDailyRoutine(long currentTick) {
        String currentPhase = phase(currentTick);
        return "utility:daily_routine:phase="
            + currentPhase
            + ":tasks="
            + DAILY_ROUTINE_TASKS;
    }

    private String routineMode(String context, String phase) {
        if (containsAny(context, "critical", "unsafe", "danger")) {
            return "urgent";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "recover";
        }
        if ("prepare_sleep".equals(phase) || "sleep".equals(phase)) {
            return "rest";
        }
        return "routine";
    }

    private String routineFocus(String context, String phase) {
        if ("prepare_sleep".equals(phase) || "sleep".equals(phase) || containsAny(context, "night", "sleep", "bed")) {
            return "sleep";
        }
        if (containsAny(context, "food", "hunger", "brew")) {
            return "sustain";
        }
        return phase;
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
