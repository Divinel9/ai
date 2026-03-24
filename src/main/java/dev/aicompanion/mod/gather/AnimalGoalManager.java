package dev.aicompanion.mod.gather;

import java.util.Locale;

final class AnimalGoalManager {
    String emitCode(String animalType, int current, int target) {
        String progress;
        if (current < target) {
            progress = "grow";
        } else if (current > target) {
            progress = "trim";
        } else {
            progress = "hold";
        }
        return "animal:goal:type=" + normalize(animalType)
            + ":current=" + Math.max(0, current)
            + ":target=" + Math.max(0, target)
            + ":mode=" + progress;
    }

    private String normalize(String animalType) {
        return animalType == null || animalType.isBlank() ? "animal" : animalType.toLowerCase(Locale.ROOT);
    }
}
