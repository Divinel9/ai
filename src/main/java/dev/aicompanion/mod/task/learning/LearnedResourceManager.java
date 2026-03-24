package dev.aicompanion.mod.task.learning;

import java.util.HashMap;
import java.util.Map;

public final class LearnedResourceManager {
    private static final int DEFAULT_STOCK_TARGET = 32;
    private final Map<String, Integer> usageByResource = new HashMap<>();

    public int getRecommendedStock(String item, ResourceConsumptionLearner learner) {
        return learner == null ? 16 : Math.max(1, learner.predictShortage(item) * 2);
    }

    public void recordUsage(String resource, int amount) {
        if (resource == null || resource.isBlank()) {
            return;
        }
        this.usageByResource.merge(resource, Math.max(0, amount), Integer::sum);
    }

    public int getPredictedUsage(String resource, int days) {
        if (days <= 0) {
            return 0;
        }
        return this.usageByResource.getOrDefault(resource, 0) * days;
    }

    public boolean shouldStockpile(String resource, int currentAmount) {
        int predicted = getPredictedUsage(resource, 1);
        int threshold = Math.max(DEFAULT_STOCK_TARGET, predicted);
        return currentAmount < threshold;
    }
}
