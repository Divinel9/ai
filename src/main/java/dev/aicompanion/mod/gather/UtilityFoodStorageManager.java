package dev.aicompanion.mod.gather;

import java.util.Comparator;
import java.util.Map;

final class UtilityFoodStorageManager {
    static final int STORAGE_TARGET = 24;
    static final int MIN_FOOD_RESERVE = 8;

    int store(String foodType, int amount, int currentStock) {
        return Math.max(0, currentStock) + Math.max(0, amount);
    }

    int retrieve(String foodType, int amount, int currentStock) {
        return Math.max(0, Math.max(0, currentStock) - Math.max(0, amount));
    }

    String getBestFood(Map<String, Integer> stock) {
        if (stock == null || stock.isEmpty()) {
            return "bread";
        }
        return stock.entrySet().stream()
            .filter(entry -> entry.getValue() != null && entry.getValue() > 0)
            .max(Map.Entry.<String, Integer>comparingByValue(Comparator.naturalOrder()))
            .map(Map.Entry::getKey)
            .orElse("bread");
    }

    int getStorageCapacity(int chestCount) {
        return Math.max(0, chestCount) * 27 * 64;
    }

    String emitCode(String food, int stored) {
        return "survival:food_storage:food=" + (food == null || food.isBlank() ? "food" : food)
            + ":stored=" + Math.max(0, stored);
    }

    boolean shouldStore(int foodCount, int storageSlots) {
        return foodCount >= MIN_FOOD_RESERVE && storageSlots > 0;
    }

    String emitCode(int stored, int target) {
        return "survival:food_storage:stored=" + Math.max(0, stored) + ":target=" + Math.max(0, target);
    }

    String emitCode(int stored, int target, String context, int failureCount) {
        String normalizedContext = normalize(context);
        return "survival:food_storage:stored=" + Math.max(0, stored)
            + ":target=" + Math.max(0, target)
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + storageMode(normalizedContext)
            + ":focus=" + storageFocus(normalizedContext);
    }

    private String storageMode(String context) {
        if (containsAny(context, "critical", "unsafe", "danger")) {
            return "reserve";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "restock";
        }
        return "store";
    }

    private String storageFocus(String context) {
        if (containsAny(context, "night", "sleep", "bed")) {
            return "sleep";
        }
        if (containsAny(context, "food", "hunger", "campfire")) {
            return "food";
        }
        return "storage";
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
