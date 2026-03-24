package dev.aicompanion.mod.gather;

import java.util.HashMap;
import java.util.Map;

final class AnimalBreedingQuota {
    static final int DEFAULT_QUOTA = 10;

    private final Map<String, Integer> quotaByAnimalType = new HashMap<>();

    void setQuota(String animalType, int targetCount) {
        if (animalType == null || animalType.isBlank()) {
            return;
        }
        quotaByAnimalType.put(animalType.toLowerCase(java.util.Locale.ROOT), Math.max(0, targetCount));
    }

    boolean isQuotaMet(String animalType, int current) {
        int quota = quotaByAnimalType.getOrDefault(
            animalType == null || animalType.isBlank() ? "animal" : animalType.toLowerCase(java.util.Locale.ROOT),
            DEFAULT_QUOTA
        );
        return Math.max(0, current) >= quota;
    }

    String emitCode(String animalType, int current) {
        return "animal:quota:type="
            + (animalType == null || animalType.isBlank() ? "animal" : animalType.toLowerCase(java.util.Locale.ROOT))
            + ":met=" + isQuotaMet(animalType, current);
    }
}
