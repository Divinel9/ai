package dev.aicompanion.mod.gather;

import java.util.Locale;
import java.util.Map;

final class UtilitySurvivalHungerResponse {
    static final int HUNGER_CRITICAL_LEVEL = 6;

    String respondToHunger(int foodLevel, Map<String, Integer> foodInventory) {
        { String __r = respondToHunger(foodLevel, foodInventory, "", 0); int __pi = __r.indexOf(":pressure="); return __pi >= 0 ? __r.substring(0, __pi) : __r; }
    }

    String respondToHunger(int foodLevel, Map<String, Integer> foodInventory, String context, int failureCount) {
        int safeFoodLevel = Math.max(0, foodLevel);
        String choice = pickFood(foodInventory);
        String mode = safeFoodLevel <= HUNGER_CRITICAL_LEVEL ? "eat_now" : "monitor";
        String normalizedContext = normalize(context);
        return "survival:hunger:level=" + safeFoodLevel
            + ":action=" + mode
            + ":food=" + choice
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + hungerMode(normalizedContext, safeFoodLevel)
            + ":focus=" + hungerFocus(normalizedContext, choice);
    }

    private String pickFood(Map<String, Integer> foodInventory) {
        if (foodInventory == null || foodInventory.isEmpty()) {
            return "none";
        }
        for (String candidate : java.util.List.of("golden_apple", "cooked_beef", "bread", "carrot")) {
            if (foodInventory.getOrDefault(candidate, 0) > 0) {
                return candidate;
            }
        }
        return foodInventory.keySet().stream().findFirst().orElse("none");
    }

    private String hungerMode(String context, int foodLevel) {
        if (foodLevel <= HUNGER_CRITICAL_LEVEL || containsAny(context, "critical", "unsafe", "danger")) {
            return "urgent";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "recover";
        }
        return "sustain";
    }

    private String hungerFocus(String context, String choice) {
        if ("golden_apple".equals(choice) || containsAny(context, "hostile", "raid", "phantom")) {
            return "combat";
        }
        if (containsAny(context, "night", "sleep", "bed")) {
            return "reserve";
        }
        return "food";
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
