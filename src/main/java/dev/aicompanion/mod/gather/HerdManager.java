package dev.aicompanion.mod.gather;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

final class HerdManager {
    static final int OPTIMAL_HERD_SIZE = 8;
    static final int MAX_HERD_SIZE = 16;

    private final Map<String, Integer> herdCounts = new HashMap<>();

    void updateCount(String animalType, int count) {
        this.herdCounts.put(normalize(animalType), Math.max(0, count));
    }

    boolean needsBreeding(String animalType) {
        return this.herdCounts.getOrDefault(normalize(animalType), 0) < OPTIMAL_HERD_SIZE;
    }

    boolean needsCulling(String animalType) {
        return this.herdCounts.getOrDefault(normalize(animalType), 0) > MAX_HERD_SIZE;
    }

    int getCount(String animalType) {
        return this.herdCounts.getOrDefault(normalize(animalType), 0);
    }

    String emitCode(String animalType) {
        return "animal:herd:type=" + normalize(animalType) + ":count=" + getCount(animalType);
    }

    private String normalize(String animalType) {
        return animalType == null || animalType.isBlank() ? "animal" : animalType.toLowerCase(Locale.ROOT);
    }
}
