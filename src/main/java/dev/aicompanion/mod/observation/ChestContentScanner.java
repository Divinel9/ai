package dev.aicompanion.mod.observation;

import java.util.LinkedHashMap;
import java.util.Map;

public record ChestContentScanner(int totalItems, int uniqueItems, String valueRating, String topItem) {
    public ChestContentScanner {
        totalItems = Math.max(0, totalItems);
        uniqueItems = Math.max(0, uniqueItems);
        valueRating = valueRating == null || valueRating.isBlank() ? "low" : valueRating;
        topItem = ObservationAdapterSupport.normalizeToken(topItem);
    }

    public static ChestContentScanner scan(Map<String, Integer> items) {
        Map<String, Integer> safe = items == null ? Map.of() : new LinkedHashMap<>(items);
        int total = ObservationAdapterSupport.sumCounts(safe);
        int unique = safe.size();
        String top = ObservationAdapterSupport.dominantKey(safe);
        String value = total >= 128 ? "treasure" : (total >= 48 ? "high" : (total >= 16 ? "medium" : "low"));
        return new ChestContentScanner(total, unique, value, top);
    }

    public String summary() {
        return "items=" + this.totalItems + ",unique=" + this.uniqueItems + ",value=" + this.valueRating + ",top=" + this.topItem;
    }

    public String statusCode() {
        return "observation:chest_content:items=" + this.totalItems
            + ":unique=" + this.uniqueItems
            + ":value=" + this.valueRating
            + ":top=" + this.topItem;
    }
}
