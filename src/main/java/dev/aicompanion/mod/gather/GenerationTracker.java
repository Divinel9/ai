package dev.aicompanion.mod.gather;

import java.util.HashMap;
import java.util.Map;

final class GenerationTracker {
    private final Map<String, Integer> generations = new HashMap<>();

    void registerOriginal(String animalId) {
        if (animalId == null || animalId.isBlank()) {
            return;
        }
        this.generations.putIfAbsent(animalId, 0);
    }

    void recordBirth(String animalId, String parent1Id, String parent2Id) {
        if (animalId == null || animalId.isBlank()) {
            return;
        }
        int parentGeneration = Math.max(getGeneration(parent1Id), getGeneration(parent2Id));
        this.generations.put(animalId, parentGeneration + 1);
    }

    int getGeneration(String animalId) {
        if (animalId == null || animalId.isBlank()) {
            return 0;
        }
        return this.generations.getOrDefault(animalId, 0);
    }

    boolean shouldCullFirst(String animalId, int threshold) {
        return getGeneration(animalId) >= Math.max(0, threshold);
    }

    String emitCode(String animalId) {
        return "animal:generation:id=" + (animalId == null || animalId.isBlank() ? "unknown" : animalId)
            + ":value=" + getGeneration(animalId);
    }
}
