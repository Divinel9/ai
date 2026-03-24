package dev.aicompanion.mod.gather;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

final class UtilityExplorationChecklist {
    static final int SUPPLY_PER_DAY_FOOD = 8;
    static final int MIN_TORCHES = 32;
    static final int MIN_FOOD_FOR_EXPEDITION = 32;

    List<String> missing(boolean hasFood, boolean hasWeapon, boolean hasTorches, boolean hasBed) {
        List<String> missing = new ArrayList<>();
        if (!hasFood) {
            missing.add("food");
        }
        if (!hasWeapon) {
            missing.add("weapon");
        }
        if (!hasTorches) {
            missing.add("torches");
        }
        if (!hasBed) {
            missing.add("bed");
        }
        return List.copyOf(missing);
    }

    boolean ready(int foodCount, boolean hasWeapon, int torchCount, boolean hasBed) {
        return foodCount >= MIN_FOOD_FOR_EXPEDITION && hasWeapon && torchCount >= MIN_TORCHES && hasBed;
    }

    String emitCode(boolean ready, List<String> missing) {
        List<String> safeMissing = missing == null ? List.of() : missing;
        return "survival:explore_prep:ready=" + ready
            + ":missing=" + (safeMissing.isEmpty() ? "none" : String.join(",", safeMissing));
    }

    String emitCode(boolean ready, List<String> missing, String context, int failureCount) {
        List<String> safeMissing = missing == null ? List.of() : missing;
        String normalizedContext = normalize(context);
        return "survival:explore_prep:ready=" + ready
            + ":missing=" + (safeMissing.isEmpty() ? "none" : String.join(",", safeMissing))
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + checklistMode(normalizedContext, ready)
            + ":focus=" + checklistFocus(normalizedContext, safeMissing);
    }

    String generateExpeditionSupplyList(String destination, int duration) {
        String safeDestination = destination == null || destination.isBlank() ? "unknown" : destination;
        int safeDuration = Math.max(1, duration);
        int food = safeDuration * SUPPLY_PER_DAY_FOOD;
        return "survival:expedition:destination=" + safeDestination + ":days=" + safeDuration + ":food=" + food;
    }

    private String checklistMode(String context, boolean ready) {
        if (!ready || containsAny(context, "missing", "failure", "failed", "error")) {
            return "prepare";
        }
        if (containsAny(context, "critical", "unsafe", "danger")) {
            return "secure";
        }
        return "ready";
    }

    private String checklistFocus(String context, List<String> missing) {
        if (missing.contains("bed") || containsAny(context, "night", "sleep", "bed")) {
            return "shelter";
        }
        if (missing.contains("food") || containsAny(context, "food", "hunger")) {
            return "supplies";
        }
        return missing.isEmpty() ? "explore" : missing.get(0);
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
