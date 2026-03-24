package dev.aicompanion.mod.gather;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

final class FoodDiversityTracker {
    static final int DIVERSITY_WINDOW = 10;
    static final float SAME_FOOD_MAX_RATIO = 0.5F;
    private static final String DIVERSITY_CODE = "gather:food_diversity";

    String trackFoodDiversity(List<String> recentFoodConsumed) {
        List<String> safeHistory = recentFoodConsumed == null ? List.of() : recentFoodConsumed.stream()
            .filter(item -> item != null && !item.isBlank())
            .map(FoodDiversityTracker::normalize)
            .toList();
        if (safeHistory.isEmpty()) {
            return DIVERSITY_CODE + ":top=none:ratio=0.00:status=unknown";
        }
        int start = Math.max(0, safeHistory.size() - DIVERSITY_WINDOW);
        List<String> window = safeHistory.subList(start, safeHistory.size());
        Map<String, Integer> counts = new HashMap<>();
        window.forEach(item -> counts.merge(item, 1, Integer::sum));
        String topItem = counts.entrySet().stream()
            .max(Map.Entry.comparingByValue())
            .map(Map.Entry::getKey)
            .orElse("none");
        int topCount = counts.getOrDefault(topItem, 0);
        float ratio = window.isEmpty() ? 0.0F : topCount / (float) window.size();
        String status = ratio > SAME_FOOD_MAX_RATIO ? "low" : "ok";
        return DIVERSITY_CODE
            + ":top=" + topItem
            + ":ratio=" + String.format(Locale.ROOT, "%.2f", ratio)
            + ":status=" + status;
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }
}
