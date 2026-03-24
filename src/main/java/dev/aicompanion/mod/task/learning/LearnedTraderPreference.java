package dev.aicompanion.mod.task.learning;

import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;

public final class LearnedTraderPreference {
    private final Map<String, int[]> traderStats = new HashMap<>();

    public String choose(Map<String, Double> satisfaction) {
        if (satisfaction == null || satisfaction.isEmpty()) {
            return "";
        }
        return satisfaction.entrySet().stream().max(Comparator.comparingDouble(Map.Entry::getValue)).map(Map.Entry::getKey).orElse("");
    }

    public void recordTrade(String villagerType, boolean wasProfitable) {
        if (villagerType == null || villagerType.isBlank()) {
            return;
        }
        int[] stats = this.traderStats.computeIfAbsent(villagerType, ignored -> new int[2]);
        stats[0]++;
        if (wasProfitable) {
            stats[1]++;
        }
    }

    public String getPreferredTrader() {
        return this.traderStats.entrySet().stream()
            .max(Comparator.comparingDouble(entry -> successRate(entry.getKey())))
            .map(Map.Entry::getKey)
            .orElse("");
    }

    public boolean shouldTrade(String villagerType, int emeraldCost) {
        return successRate(villagerType) >= 0.5D && emeraldCost <= 12;
    }

    private double successRate(String villagerType) {
        int[] stats = this.traderStats.get(villagerType);
        if (stats == null || stats[0] <= 0) {
            return 0.0D;
        }
        return stats[1] / (double) stats[0];
    }
}
