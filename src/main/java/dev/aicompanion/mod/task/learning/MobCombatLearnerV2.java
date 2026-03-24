package dev.aicompanion.mod.task.learning;

import java.util.Comparator;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public final class MobCombatLearnerV2 {
    public static final int COMBAT_LEARNING_SAMPLES = 3;
    private final Map<String, StrategyStats> strategyStats = new HashMap<>();

    public void recordCombat(String mobType, String strategy, boolean won, float damageReceived) {
        String key = key(mobType, strategy);
        if (key.isBlank()) {
            return;
        }
        StrategyStats stats = this.strategyStats.computeIfAbsent(key, ignored -> new StrategyStats());
        stats.samples++;
        if (won) {
            stats.wins++;
        }
        stats.totalDamage += Math.max(0.0f, damageReceived);
    }

    public CombatAdvice getAdvice(String mobType) {
        String normalizedMobType = normalize(mobType);
        if (normalizedMobType.isBlank()) {
            return new CombatAdvice("", 0.0f, 0.0f);
        }
        return this.strategyStats.entrySet().stream()
            .filter(entry -> entry.getKey().startsWith(normalizedMobType + ":"))
            .filter(entry -> entry.getValue().samples >= COMBAT_LEARNING_SAMPLES)
            .max(Comparator.<Map.Entry<String, StrategyStats>>comparingDouble(entry -> entry.getValue().successRate())
                .thenComparing(entry -> -entry.getValue().averageDamage())
                .thenComparing(Map.Entry::getKey))
            .map(entry -> new CombatAdvice(
                entry.getKey().substring(entry.getKey().indexOf(':') + 1),
                (float) entry.getValue().successRate(),
                entry.getValue().averageDamage()
            ))
            .orElse(new CombatAdvice("", 0.0f, 0.0f));
    }

    private static String key(String mobType, String strategy) {
        String normalizedMob = normalize(mobType);
        String normalizedStrategy = normalize(strategy);
        if (normalizedMob.isBlank() || normalizedStrategy.isBlank()) {
            return "";
        }
        return normalizedMob + ":" + normalizedStrategy;
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }

    private static final class StrategyStats {
        private int wins;
        private int samples;
        private float totalDamage;

        private double successRate() {
            return samples == 0 ? 0.0d : wins / (double) samples;
        }

        private float averageDamage() {
            return samples == 0 ? 0.0f : totalDamage / samples;
        }
    }

    public record CombatAdvice(String strategy, float winRate, float averageDamage) {
        public CombatAdvice {
            strategy = strategy == null ? "" : strategy;
            winRate = Math.max(0.0f, Math.min(1.0f, winRate));
            averageDamage = Math.max(0.0f, averageDamage);
        }
    }
}
