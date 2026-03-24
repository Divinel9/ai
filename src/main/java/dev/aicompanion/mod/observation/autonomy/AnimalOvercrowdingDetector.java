package dev.aicompanion.mod.observation.autonomy;

import java.util.Map;
import java.util.Optional;

public final class AnimalOvercrowdingDetector {
    public static final int OVERCROWD_THRESHOLD = 10;

    public Optional<String> detect(Map<String, Integer> animalCounts) {
        if (animalCounts == null || animalCounts.isEmpty()) {
            return Optional.empty();
        }
        return animalCounts.entrySet().stream()
            .filter(entry -> entry.getValue() >= OVERCROWD_THRESHOLD)
            .max(Map.Entry.comparingByValue())
            .map(entry -> emitCode(entry.getKey(), entry.getValue()));
    }

    public String emitCode(String animalType, int count) {
        String safeType = animalType == null || animalType.isBlank() ? "animal" : animalType;
        return "observation:animal_overcrowding:type=" + safeType + ":count=" + Math.max(0, count);
    }
}
