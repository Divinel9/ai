package dev.aicompanion.mod.gather;

import java.util.Comparator;
import java.util.Map;

final class UtilityFoodSharingController {
    boolean shouldShare(int companionFood, int playerFood, int playerMaxFood) {
        return Math.max(0, playerFood) < Math.max(1, playerMaxFood / 2) && Math.max(0, companionFood) > 4;
    }

    int getShareAmount(int companionFood, int playerDeficit) {
        int maxShare = Math.max(0, companionFood) / 2;
        return Math.min(maxShare, Math.max(0, playerDeficit));
    }

    String getBestFoodToShare(Map<String, Integer> inventory) {
        if (inventory == null || inventory.isEmpty()) {
            return "bread";
        }
        return inventory.entrySet().stream()
            .filter(entry -> entry.getValue() != null && entry.getValue() > 0)
            .max(Map.Entry.<String, Integer>comparingByValue(Comparator.naturalOrder()))
            .map(Map.Entry::getKey)
            .orElse("bread");
    }

    String emitCode(String food, int shared) {
        return "survival:food_share:food=" + (food == null || food.isBlank() ? "food" : food)
            + ":shared=" + Math.max(0, shared);
    }

    int portions(int foodCount, int allies) {
        if (foodCount <= 0 || allies <= 0) {
            return 0;
        }
        return Math.min(allies, Math.max(1, foodCount / 6));
    }

    boolean shouldShare(int foodCount, int allies) {
        return portions(foodCount, allies) > 0;
    }

    String emitCode(int portions, int allies) {
        return "survival:food_share:portions=" + Math.max(0, portions) + ":allies=" + Math.max(0, allies);
    }

    String emitCode(int portions, int allies, String context, int failureCount) {
        String normalizedContext = normalize(context);
        return "survival:food_share:portions=" + Math.max(0, portions)
            + ":allies=" + Math.max(0, allies)
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + shareMode(normalizedContext)
            + ":focus=" + shareFocus(normalizedContext);
    }

    private String shareMode(String context) {
        if (containsAny(context, "critical", "unsafe", "danger")) {
            return "reserve";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "recover";
        }
        return "share";
    }

    private String shareFocus(String context) {
        if (containsAny(context, "night", "sleep", "bed")) {
            return "sleep";
        }
        if (containsAny(context, "food", "hunger", "allies")) {
            return "food";
        }
        return "sharing";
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
