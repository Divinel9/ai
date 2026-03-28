package dev.aicompanion.mod.gather;

import java.util.List;
import java.util.Optional;

final class BreedingOptimizer {
    static final long BREED_COOLDOWN = 6000L;

    boolean shouldBreed(String animalType, int currentCount, int targetCount) {
        return currentCount < targetCount;
    }

    Optional<List<String>> selectPair(List<String> animals) {
        if (animals == null || animals.size() < 2 || animals.get(0) == null || animals.get(1) == null) {
            return Optional.empty();
        }
        return Optional.of(List.of(animals.get(0), animals.get(1)));
    }

    boolean isCooldownOver(long lastBreedTick, long currentTick) {
        return currentTick - lastBreedTick >= BREED_COOLDOWN;
    }

    String optimizerStatusCode(String animalType, int currentCount, int targetCount) {
        return "animal:breed_optimizer:type=" + normalize(animalType) + ":need=" + Math.max(0, targetCount - currentCount);
    }

    private String normalize(String animalType) {
        return animalType == null || animalType.isBlank() ? "animal" : animalType;
    }
}
