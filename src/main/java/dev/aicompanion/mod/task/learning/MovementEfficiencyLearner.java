package dev.aicompanion.mod.task.learning;

import java.util.HashMap;
import java.util.Map;

public final class MovementEfficiencyLearner {
    private final Map<String, Long> routeDurations = new HashMap<>();

    public void record(String routeId, long ticks) {
        if (routeId != null && !routeId.isBlank()) {
            this.routeDurations.put(routeId, ticks);
        }
    }

    public String getBestRoute() {
        return this.routeDurations.entrySet().stream()
            .min(Map.Entry.comparingByValue())
            .map(Map.Entry::getKey)
            .orElse("");
    }
}
