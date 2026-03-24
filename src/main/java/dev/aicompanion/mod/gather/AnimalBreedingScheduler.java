package dev.aicompanion.mod.gather;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

final class AnimalBreedingScheduler {
    static final int DEFAULT_TARGET_PER_TYPE = 8;
    static final int BREEDING_COOLDOWN_TICKS = 6000;
    static final int MIN_FOOD_FOR_BREEDING = 4;

    private final Map<String, Long> nextBreedTickByAnimal = new HashMap<>();
    private final Map<String, Integer> targetCountByAnimal = new HashMap<>();

    long schedule(String animalType, long currentTick) {
        long nextTick = Math.max(0L, currentTick) + BREEDING_COOLDOWN_TICKS;
        this.nextBreedTickByAnimal.put(normalize(animalType), nextTick);
        return nextTick;
    }

    long getNextBreedTime(String animalType) {
        return this.nextBreedTickByAnimal.getOrDefault(normalize(animalType), 0L);
    }

    void setTarget(String animalType, int target) {
        this.targetCountByAnimal.put(normalize(animalType), Math.max(0, target));
    }

    int getTarget(String animalType) {
        return this.targetCountByAnimal.getOrDefault(normalize(animalType), DEFAULT_TARGET_PER_TYPE);
    }

    boolean shouldBreed(String animalType, int currentCount, int availableFood, long currentTick) {
        return currentCount >= 2
            && currentCount < getTarget(animalType)
            && availableFood >= MIN_FOOD_FOR_BREEDING
            && currentTick >= getNextBreedTime(animalType);
    }

    int breedDeficit(String animalType, int currentCount) {
        return Math.max(0, getTarget(animalType) - Math.max(0, currentCount));
    }

    String emitCode(String animalType, long nextTick) {
        return "animal:breed:type=" + normalize(animalType)
            + ":next=" + Math.max(0L, nextTick);
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "animal" : value.toLowerCase(Locale.ROOT);
    }
}
