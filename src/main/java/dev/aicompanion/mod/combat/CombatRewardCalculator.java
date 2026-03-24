package dev.aicompanion.mod.combat;

import java.util.Locale;
import java.util.Map;

public final class CombatRewardCalculator {
    private static final int DEFAULT_XP_REWARD = 3;
    private static final double HIGH_EFFICIENCY_RATIO = 3.0D;
    private static final double SOLID_EFFICIENCY_RATIO = 1.5D;
    private static final long FAST_COMBAT_TICKS = 200L;
    private static final long STEADY_COMBAT_TICKS = 400L;

    public RewardBreakdown calculate(
        String hostileType,
        int killCount,
        double damageDealt,
        double damageTaken,
        long durationTicks,
        Map<String, Integer> predictedLoot
    ) {
        String normalizedType = normalizeHostileType(hostileType);
        Map<String, Integer> safeLoot = predictedLoot == null ? Map.of() : predictedLoot;
        int predictedXp = Math.max(DEFAULT_XP_REWARD, safeLoot.getOrDefault("experience", 0));
        int itemCount = safeLoot.entrySet().stream()
            .filter(entry -> !"experience".equals(entry.getKey()))
            .mapToInt(entry -> Math.max(0, entry.getValue()))
            .sum();
        boolean rareReward = itemCount > 0;
        int estimatedXp = predictedXp + Math.max(0, Math.round((float) damageDealt / 4.0F)) + Math.max(0, killCount - 1) + (rareReward ? 1 : 0);
        String grade = grade(damageDealt, damageTaken, durationTicks, rareReward);
        String bestItemType = safeLoot.entrySet().stream()
            .filter(entry -> !"experience".equals(entry.getKey()))
            .max(Map.Entry.<String, Integer>comparingByValue().thenComparing(Map.Entry.comparingByKey()))
            .map(Map.Entry::getKey)
            .orElse("experience");
        String summaryCode = "combat:reward:mob=" + normalizedType
            + ":xp=" + estimatedXp
            + ":items=" + itemCount
            + ":grade=" + grade
            + ":rare=" + rareReward;
        return new RewardBreakdown(normalizedType, estimatedXp, itemCount, rareReward, grade, bestItemType, summaryCode);
    }

    private static String grade(double damageDealt, double damageTaken, long durationTicks, boolean rareReward) {
        double ratio = damageTaken <= 0.0D ? damageDealt : damageDealt / Math.max(1.0D, damageTaken);
        if (ratio >= HIGH_EFFICIENCY_RATIO && durationTicks <= FAST_COMBAT_TICKS) {
            return rareReward ? "S" : "A";
        }
        if (ratio >= SOLID_EFFICIENCY_RATIO && durationTicks <= STEADY_COMBAT_TICKS) {
            return rareReward ? "A" : "B";
        }
        if (ratio >= 1.0D) {
            return "C";
        }
        return "D";
    }

    private static String normalizeHostileType(String hostileType) {
        if (hostileType == null || hostileType.isBlank()) {
            return "unknown";
        }
        return hostileType.toLowerCase(Locale.ROOT)
            .replace("minecraft:", "")
            .replaceAll("[^a-z0-9]+", "_")
            .replaceAll("_+", "_")
            .replaceAll("^_|_$", "");
    }

    public record RewardBreakdown(
        String hostileType,
        int estimatedXp,
        int itemCount,
        boolean rareReward,
        String grade,
        String bestItemType,
        String summaryCode
    ) {
    }
}
