package dev.aicompanion.mod.gather;

import java.util.HashMap;
import java.util.Map;

final class AnimalFeedStorageManager {
    static final int FEED_PER_ANIMAL_PER_DAY = 2;

    private final Map<String, Integer> feedStockByType = new HashMap<>();

    void setFeedStock(String feedType, int count) {
        if (feedType == null || feedType.isBlank()) {
            return;
        }
        feedStockByType.put(feedType.toLowerCase(java.util.Locale.ROOT), Math.max(0, count));
    }

    int checkFeedStock(String feedType) {
        if (feedType == null || feedType.isBlank()) {
            return 0;
        }
        return feedStockByType.getOrDefault(feedType.toLowerCase(java.util.Locale.ROOT), 0);
    }

    int estimateDaysOfFeed(String feedType, int animalCount) {
        int stock = checkFeedStock(feedType);
        int dailyUsage = Math.max(1, Math.max(0, animalCount) * FEED_PER_ANIMAL_PER_DAY);
        return stock / dailyUsage;
    }

    String emitCode(String feedType, int animalCount) {
        return "animal:feed_stock:type="
            + (feedType == null || feedType.isBlank() ? "feed" : feedType.toLowerCase(java.util.Locale.ROOT))
            + ":days=" + estimateDaysOfFeed(feedType, animalCount);
    }
}
