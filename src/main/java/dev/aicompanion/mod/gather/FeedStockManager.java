package dev.aicompanion.mod.gather;

import java.util.Locale;
import java.util.Map;

final class FeedStockManager {
    static final int MIN_FEED_PER_ANIMAL = 4;
    static final long FEED_DEPLETION_TICK_UNIT = 1200L;

    record FeedStatus(String feedItem, int required, int available, boolean sufficient) {}

    FeedStatus checkFeedStock(String animalType, int animalCount, Map<String, Integer> inventory) {
        String feedItem = switch ((animalType == null ? "" : animalType.toLowerCase(Locale.ROOT))) {
            case "cow", "sheep" -> "wheat";
            case "pig" -> "carrot";
            case "chicken" -> "wheat_seeds";
            default -> "feed";
        };
        int required = Math.max(0, animalCount) * MIN_FEED_PER_ANIMAL;
        int available = inventory == null ? 0 : Math.max(0, inventory.getOrDefault(feedItem, 0));
        return new FeedStatus(feedItem, required, available, available >= required);
    }

    String emitCode(String animalType, FeedStatus status) {
        FeedStatus normalized = status == null ? new FeedStatus("feed", 0, 0, false) : status;
        return "animal:feed:type=" + (animalType == null || animalType.isBlank() ? "animal" : animalType)
            + ":item=" + normalized.feedItem()
            + ":available=" + normalized.available()
            + ":required=" + normalized.required();
    }

    long predictFeedShortage(String animalType, int available, int animalCount) {
        if (animalCount <= 0) {
            return Long.MAX_VALUE;
        }
        int normalizedAvailable = Math.max(0, available);
        return (normalizedAvailable / Math.max(1, animalCount)) * FEED_DEPLETION_TICK_UNIT;
    }

    String emitPredictionCode(String animalType, FeedStatus status, long depletesInTicks) {
        FeedStatus normalized = status == null ? new FeedStatus("feed", 0, 0, false) : status;
        return "animal:feed_low:type=" + normalized.feedItem()
            + ":remaining=" + normalized.available()
            + ":depletes_in=" + Math.max(0L, depletesInTicks);
    }
}
