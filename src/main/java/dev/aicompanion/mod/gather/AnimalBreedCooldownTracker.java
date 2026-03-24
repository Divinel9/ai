package dev.aicompanion.mod.gather;

import java.util.HashMap;
import java.util.Map;

final class AnimalBreedCooldownTracker {
    static final long BREED_COOLDOWN_TICKS = 6000L;
    static final long TRACKER_CLEANUP_INTERVAL = 12000L;
    static final int MAX_TRACKED_ANIMALS = 100;

    private final Map<String, Long> lastBreedTickByAnimal = new HashMap<>();

    void recordBreeding(String animalId, long tick) {
        if (animalId == null || animalId.isBlank()) {
            return;
        }
        lastBreedTickByAnimal.put(animalId.toLowerCase(java.util.Locale.ROOT), Math.max(0L, tick));
    }

    boolean canBreed(String animalId, long currentTick) {
        if (animalId == null || animalId.isBlank()) {
            return false;
        }
        long lastTick = lastBreedTickByAnimal.getOrDefault(animalId.toLowerCase(java.util.Locale.ROOT), Long.MIN_VALUE / 4);
        return currentTick - lastTick >= BREED_COOLDOWN_TICKS;
    }

    long remainingTicks(String animalId, long currentTick) {
        if (animalId == null || animalId.isBlank()) {
            return BREED_COOLDOWN_TICKS;
        }
        long lastTick = lastBreedTickByAnimal.getOrDefault(animalId.toLowerCase(java.util.Locale.ROOT), Long.MIN_VALUE / 4);
        return Math.max(0L, BREED_COOLDOWN_TICKS - (currentTick - lastTick));
    }

    void cleanup(long currentTick) {
        if (this.lastBreedTickByAnimal.size() <= MAX_TRACKED_ANIMALS) {
            return;
        }
        this.lastBreedTickByAnimal.entrySet().removeIf(entry -> currentTick - entry.getValue() > TRACKER_CLEANUP_INTERVAL);
    }

    String emitCode(String animalId, long currentTick) {
        return "animal:breed_cooldown:id="
            + (animalId == null || animalId.isBlank() ? "animal" : animalId.toLowerCase(java.util.Locale.ROOT))
            + ":ready=" + canBreed(animalId, currentTick)
            + ":remaining=" + remainingTicks(animalId, currentTick);
    }
}
