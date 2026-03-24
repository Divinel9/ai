package dev.aicompanion.mod.gather;

import java.util.Comparator;
import java.util.Locale;
import java.util.Map;

final class UtilityFoodSlaughterDecider {
    boolean shouldSlaughter(int foodStock, int animalCount, int minBreedingPair) {
        int minimumKeep = Math.max(2, Math.max(0, minBreedingPair) * 2);
        return Math.max(0, foodStock) < 16 && Math.max(0, animalCount) > minimumKeep;
    }

    String getSlaughterTarget(Map<String, Integer> animals, int minKeep) {
        if (animals == null || animals.isEmpty()) {
            return "animal";
        }
        int safeMinKeep = Math.max(0, minKeep);
        return animals.entrySet().stream()
            .filter(entry -> entry.getValue() != null && entry.getValue() > safeMinKeep)
            .max(Map.Entry.<String, Integer>comparingByValue(Comparator.naturalOrder()))
            .map(Map.Entry::getKey)
            .map(this::normalize)
            .orElse("animal");
    }

    int getMeatYield(String animalType) {
        return switch (normalize(animalType)) {
            case "cow" -> 3;
            case "pig" -> 3;
            case "sheep" -> 2;
            case "chicken" -> 1;
            case "rabbit" -> 1;
            default -> 2;
        };
    }

    String emitCode(String animal, int count, int meatYield) {
        return "survival:slaughter:animal=" + normalize(animal)
            + ":count=" + Math.max(0, count)
            + ":yield=" + Math.max(0, meatYield);
    }

    boolean shouldCull(int currentAnimals, int feedStock, int maxAnimals) {
        return currentAnimals > maxAnimals && feedStock < currentAnimals;
    }

    int surplus(int currentAnimals, int maxAnimals) {
        return Math.max(0, currentAnimals - maxAnimals);
    }

    String emitCode(String animalType, int surplus) {
        { String __r = emitCode(animalType, surplus, "", 0); int __pi = __r.indexOf(":pressure="); return __pi >= 0 ? __r.substring(0, __pi) : __r; }
    }

    String emitCode(String animalType, int surplus, String context, int failureCount) {
        String normalizedContext = normalizeContext(context);
        return "survival:slaughter:animal=" + normalize(animalType)
            + ":surplus=" + Math.max(0, surplus)
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + slaughterMode(normalizedContext, surplus)
            + ":focus=" + slaughterFocus(normalizedContext);
    }

    private String slaughterMode(String context, int surplus) {
        if (surplus > 2 && containsAny(context, "critical", "unsafe", "danger")) {
            return "urgent";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "recover";
        }
        return surplus > 0 ? "balance" : "hold";
    }

    private String slaughterFocus(String context) {
        if (containsAny(context, "food", "hunger")) {
            return "food";
        }
        if (containsAny(context, "night", "sleep", "bed")) {
            return "reserve";
        }
        return "livestock";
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

    private String normalizeContext(String value) {
        return value == null || value.isBlank() ? "survival" : value.toLowerCase(Locale.ROOT);
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "animal" : value.toLowerCase(Locale.ROOT);
    }
}
