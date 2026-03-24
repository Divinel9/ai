package dev.aicompanion.mod.task.learning;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public final class CombatStyleLearner {
    public static final int STYLE_OPTIONS = 5;
    public static final int MIN_COMBAT_SAMPLES = 10;
    public static final double STYLE_SWITCH_THRESHOLD = 0.3D;
    private final Map<String, String> styles = new HashMap<>();
    private final Map<String, Map<String, CombatStats>> enemyStyleStats = new HashMap<>();
    private final Map<String, Integer> styleWins = new HashMap<>();

    public void record(String enemyType, String style) {
        recordCombat(style, enemyType, true, 0);
    }

    public String getStyle(String enemyType) {
        String normalizedEnemy = normalize(enemyType);
        if (normalizedEnemy.isBlank()) {
            return "default";
        }
        return this.styles.getOrDefault(normalizedEnemy, "default");
    }

    public void recordCombat(String style, String enemyType, boolean won, int damageTaken) {
        String normalizedEnemy = normalize(enemyType);
        String normalizedStyle = normalize(style);
        if (normalizedEnemy.isBlank() || normalizedStyle.isBlank()) {
            return;
        }
        CombatStats stats = this.enemyStyleStats
            .computeIfAbsent(normalizedEnemy, ignored -> new HashMap<>())
            .computeIfAbsent(normalizedStyle, ignored -> new CombatStats());
        stats.record(won, damageTaken);
        if (won) {
            this.styleWins.merge(normalizedStyle, 1, Integer::sum);
        }
        this.styles.put(normalizedEnemy, selectBestStyle(normalizedEnemy));
    }

    public String getBestStyle(String enemyType) {
        String normalizedEnemy = normalize(enemyType);
        if (!normalizedEnemy.isBlank()) {
            return this.styles.getOrDefault(normalizedEnemy, selectBestStyle(normalizedEnemy));
        }
        return this.styleWins.entrySet().stream()
            .max(Map.Entry.comparingByValue())
            .map(Map.Entry::getKey)
            .orElse("default");
    }

    public double getStyleEffectiveness(String style) {
        String normalizedStyle = normalize(style);
        if (normalizedStyle.isBlank()) {
            return 0.0D;
        }
        double totalScore = this.enemyStyleStats.values().stream()
            .flatMap(styleMap -> styleMap.values().stream())
            .mapToDouble(CombatStats::score)
            .sum();
        if (totalScore <= 0.0D) {
            return 0.0D;
        }
        double styleScore = this.enemyStyleStats.values().stream()
            .map(styleMap -> styleMap.get(normalizedStyle))
            .filter(java.util.Objects::nonNull)
            .mapToDouble(CombatStats::score)
            .sum();
        return Math.max(0.0D, Math.min(1.0D, styleScore / totalScore));
    }

    public boolean shouldAdapt(String currentStyle, String enemyType) {
        String bestStyle = getBestStyle(enemyType);
        String normalizedCurrent = normalize(currentStyle);
        if (bestStyle.equals(normalizedCurrent)) {
            return false;
        }
        double bestScore = effectivenessAgainstEnemy(bestStyle, enemyType);
        double currentScore = effectivenessAgainstEnemy(normalizedCurrent, enemyType);
        return bestScore - currentScore >= STYLE_SWITCH_THRESHOLD;
    }

    public double effectivenessAgainstEnemy(String style, String enemyType) {
        String normalizedEnemy = normalize(enemyType);
        String normalizedStyle = normalize(style);
        CombatStats stats = this.enemyStyleStats.getOrDefault(normalizedEnemy, Map.of()).get(normalizedStyle);
        return stats == null ? 0.0D : stats.score();
    }

    private String selectBestStyle(String enemyType) {
        Map<String, CombatStats> stylesByEnemy = this.enemyStyleStats.getOrDefault(enemyType, Map.of());
        return stylesByEnemy.entrySet().stream()
            .filter(entry -> entry.getValue().attempts >= Math.max(1, MIN_COMBAT_SAMPLES / 2))
            .max(Map.Entry.<String, CombatStats>comparingByValue(java.util.Comparator.comparingDouble(CombatStats::score)))
            .map(Map.Entry::getKey)
            .orElseGet(() -> this.styleWins.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse("default"));
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }

    private static final class CombatStats {
        private int attempts;
        private int wins;
        private int damageTaken;

        private void record(boolean won, int damageTaken) {
            this.attempts++;
            if (won) {
                this.wins++;
            }
            this.damageTaken += Math.max(0, damageTaken);
        }

        private double score() {
            if (this.attempts <= 0) {
                return 0.0D;
            }
            double successRate = this.wins / (double) this.attempts;
            double damagePenalty = Math.min(1.0D, (this.damageTaken / (double) this.attempts) / 20.0D);
            return Math.max(0.0D, successRate - (damagePenalty * 0.4D));
        }
    }
}
