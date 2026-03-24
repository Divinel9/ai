package dev.aicompanion.mod.gather;

import java.util.HashMap;
import java.util.Map;

final class AnimalFeedOptimizer {
    static final double FEED_WASTE_TOLERANCE = 0.1D;

    Map<String, Integer> optimizeFeedDistribution(Map<String, Integer> feedStock, Map<String, Integer> animalCounts) {
        Map<String, Integer> plan = new HashMap<>();
        Map<String, Integer> safeFeedStock = feedStock == null ? Map.of() : feedStock;
        Map<String, Integer> safeAnimalCounts = animalCounts == null ? Map.of() : animalCounts;
        safeAnimalCounts.forEach((animalType, count) -> {
            int stock = safeFeedStock.getOrDefault(animalType, 0);
            int target = Math.min(Math.max(0, stock), Math.max(0, count) * 2);
            plan.put(animalType, target);
        });
        return plan;
    }

    String emitCode(Map<String, Integer> plan) {
        int types = plan == null ? 0 : plan.size();
        int total = plan == null ? 0 : plan.values().stream().mapToInt(Integer::intValue).sum();
        return "animal:feed_optimize:types=" + types + ":total=" + total + ":waste_tolerance=" + FEED_WASTE_TOLERANCE;
    }
}
