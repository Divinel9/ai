package dev.aicompanion.mod.task.learning;

import java.util.HashMap;
import java.util.Map;

public final class ResourceConsumptionLearner {
    private final Map<String, Integer> consumption = new HashMap<>();

    public void record(String item, int amount) {
        if (item != null && !item.isBlank()) {
            this.consumption.merge(item, amount, Integer::sum);
        }
    }

    public int predictShortage(String item) {
        return this.consumption.getOrDefault(item, 0);
    }
}
