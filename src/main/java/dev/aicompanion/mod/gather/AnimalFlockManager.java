package dev.aicompanion.mod.gather;

import java.util.Locale;

final class AnimalFlockManager {
    static final int FLOCK_SIZE_TOLERANCE = 2;

    String manageFlockSize(String animalType, int current, int target) {
        int normalizedCurrent = Math.max(0, current);
        int normalizedTarget = Math.max(0, target);
        int gap = normalizedCurrent - normalizedTarget;
        String mode;
        if (Math.abs(gap) <= FLOCK_SIZE_TOLERANCE) {
            mode = "hold";
        } else if (gap < 0) {
            mode = "grow";
        } else {
            mode = "reduce";
        }
        return "animal:flock:type=" + normalize(animalType)
            + ":current=" + normalizedCurrent
            + ":target=" + normalizedTarget
            + ":mode=" + mode;
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "animal" : value.toLowerCase(Locale.ROOT);
    }
}
