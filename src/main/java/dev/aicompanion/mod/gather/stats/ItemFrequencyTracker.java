package dev.aicompanion.mod.gather.stats;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public final class ItemFrequencyTracker {
    private final Map<String, Integer> itemFrequency = new HashMap<>();

    public void recordCollection(String itemId) {
        if (itemId == null || itemId.isBlank()) {
            return;
        }
        this.itemFrequency.merge(normalize(itemId), 1, Integer::sum);
    }

    public int getFrequency(String itemId) {
        if (itemId == null || itemId.isBlank()) {
            return 0;
        }
        return this.itemFrequency.getOrDefault(normalize(itemId), 0);
    }

    private static String normalize(String itemId) {
        return itemId.toLowerCase(Locale.ROOT).replace("minecraft:", "");
    }
}
