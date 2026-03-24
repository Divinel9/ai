package dev.aicompanion.mod.task.learning;

import java.util.HashMap;
import java.util.Map;

public final class LearnedCombatDecider {
    public boolean shouldFight(String enemyType, int count, float companionHealth) {
        if (companionHealth < 8.0F) {
            return false;
        }
        return count <= 2 && (enemyType == null || !enemyType.contains("warden"));
    }

    private final Map<String, int[]> fightOutcomes = new HashMap<>();
    private final Map<String, String> preferredStrategies = new HashMap<>();

    public void recordFight(String enemyType, boolean won, double healthLost) {
        String key = normalize(enemyType);
        int[] stats = this.fightOutcomes.computeIfAbsent(key, ignored -> new int[2]);
        stats[0]++;
        if (won) {
            stats[1]++;
        }
        this.preferredStrategies.put(key, healthLost < 6.0D ? "aggressive" : "cautious");
    }

    public boolean shouldFight(String enemyType) {
        int[] stats = this.fightOutcomes.get(normalize(enemyType));
        if (stats == null || stats[0] <= 0) {
            return false;
        }
        return stats[1] / (double) stats[0] >= 0.5D;
    }

    public String getPreferredStrategy(String enemyType) {
        return this.preferredStrategies.getOrDefault(normalize(enemyType), "cautious");
    }

    private static String normalize(String enemyType) {
        return enemyType == null ? "unknown" : enemyType;
    }
}
