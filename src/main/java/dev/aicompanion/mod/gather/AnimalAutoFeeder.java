package dev.aicompanion.mod.gather;

import java.util.Locale;
import java.util.Map;

final class AnimalAutoFeeder {
    static final int DELIVERY_BATCH = 4;
    static final long DEFAULT_FEED_INTERVAL = 1200L;
    static final double FEED_SCAN_RADIUS = 24.0D;
    static final long FEED_INTERVAL_TICKS = 200L;
    static final long FEED_COOLDOWN_PER_ANIMAL = 6000L;

    private final AnimalFoodPreference animalFoodPreference = new AnimalFoodPreference();

    int deliveredCount(int availableFeed, int animalCount) {
        if (availableFeed <= 0 || animalCount <= 0) {
            return 0;
        }
        int maxNeeded = Math.max(1, Math.min(DELIVERY_BATCH, animalCount));
        return Math.min(Math.max(0, availableFeed), maxNeeded);
    }

    boolean shouldFeed(String animalType, long lastFeedTick, long currentTick) {
        long interval = Math.max(FEED_INTERVAL_TICKS, getFeedInterval(animalType));
        return Math.max(0L, currentTick) - Math.max(0L, lastFeedTick) >= interval;
    }

    String getFeedItem(String animalType) {
        return this.animalFoodPreference.getPreferredFood(animalType);
    }

    long getFeedInterval(String animalType) {
        return switch (normalize(animalType)) {
            case "chicken" -> DEFAULT_FEED_INTERVAL / 2L;
            case "horse", "llama" -> DEFAULT_FEED_INTERVAL * 2L;
            case "bee" -> DEFAULT_FEED_INTERVAL / 3L;
            default -> DEFAULT_FEED_INTERVAL;
        };
    }

    Map<String, Integer> calculateFoodNeeded(Map<String, Integer> animals, int days) {
        Map<String, Integer> needed = new java.util.LinkedHashMap<>();
        if (animals == null) {
            return needed;
        }
        int normalizedDays = Math.max(1, days);
        for (java.util.Map.Entry<String, Integer> entry : animals.entrySet()) {
            String animalType = normalize(entry.getKey());
            long cycles = Math.max(1L, (24000L * normalizedDays) / Math.max(1L, getFeedInterval(animalType)));
            int required = (int) Math.min(Integer.MAX_VALUE, (long) Math.max(0, entry.getValue()) * cycles);
            needed.put(animalType, required);
        }
        return needed;
    }

    int feedNeedScore(String animalType, int herdCount, int availableFood, long lastFeedTick, long currentTick) {
        int delivered = deliveredCount(availableFood, herdCount);
        int shortage = Math.max(0, herdCount - delivered);
        int cooldownReady = shouldFeed(animalType, lastFeedTick, currentTick) ? 10 : 0;
        return Math.max(0, shortage * 5 + cooldownReady);
    }

    boolean hasMatchingFood(String animalType, Map<String, Integer> inventory) {
        Map<String, Integer> safeInventory = inventory == null ? Map.of() : inventory;
        return this.animalFoodPreference.getFoods(animalType).stream()
            .map(key -> safeInventory.getOrDefault(key, 0))
            .anyMatch(count -> count > 0);
    }

    String emitCode(String feedType, int delivered) {
        return "animal:auto_feed:type=" + normalize(feedType) + ":delivered=" + Math.max(0, delivered);
    }

    String emitCode(String animal, String food, int amount) {
        return "animal:auto_feed:type=" + normalize(animal) + ":food=" + normalize(food) + ":amount=" + Math.max(0, amount);
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "feed" : value.toLowerCase(Locale.ROOT);
    }
}
