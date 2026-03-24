package dev.aicompanion.mod.task.learning;

import java.util.HashMap;
import java.util.Map;

public final class TimeEfficiencyTracker {
    private final Map<String, int[]> dayResults = new HashMap<>();
    private final Map<String, int[]> nightResults = new HashMap<>();

    public void recordWithTime(String actionId, boolean isDay, boolean success) {
        if (actionId == null || actionId.isBlank()) {
            return;
        }
        int[] counts = (isDay ? this.dayResults : this.nightResults).computeIfAbsent(actionId, ignored -> new int[2]);
        counts[success ? 0 : 1]++;
    }

    public String getPreferredTime(String actionId) {
        double dayRate = rate(this.dayResults.get(actionId));
        double nightRate = rate(this.nightResults.get(actionId));
        return nightRate > dayRate ? "night" : "day";
    }

    public String getOptimalTime(String taskType) {
        return getPreferredTime(taskType);
    }

    private static double rate(int[] counts) {
        if (counts == null) {
            return 0.0D;
        }
        int total = counts[0] + counts[1];
        return total <= 0 ? 0.0D : (double) counts[0] / total;
    }
}
