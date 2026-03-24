package dev.aicompanion.mod.combat.strategy;

import java.util.HashMap;
import java.util.Map;

public final class CombatStatsTracker {
    static final String NBT_KEY_COMBAT_STATS = "CombatStats";
    public static final int MAX_DAMAGE_RECORDS_PER_ENEMY = 50;
    public static final double READINESS_HEALTH_WEIGHT = 0.35D;
    public static final double READINESS_FOOD_WEIGHT = 0.15D;
    public static final double READINESS_WEAPON_WEIGHT = 0.3D;
    public static final double READINESS_ARMOR_WEIGHT = 0.2D;
    private static final double MATCHUP_CONFIDENCE_WEIGHT = 0.25D;
    private static final double AVERAGE_DAMAGE_NORMALIZER = 20.0D;

    private final Map<String, Stats> statsByMob = new HashMap<>();

    public void recordBattle(CombatResult result) {
        if (result == null) {
            return;
        }
        String key = normalize(result.mobType());
        Stats stats = this.statsByMob.computeIfAbsent(key, ignored -> new Stats());
        stats.battles++;
        if (result.won()) {
            stats.wins++;
        }
        stats.damageDealt += result.damageDealt();
        stats.damageTaken += result.damageTaken();
        stats.damageSamples++;
        capDamageSamples(stats);
    }

    public double getWinRate(String mobType) {
        Stats stats = this.statsByMob.get(normalize(mobType));
        if (stats == null || stats.battles == 0) {
            return 0.0D;
        }
        return stats.wins / (double) stats.battles;
    }

    public void recordDamageTaken(String enemyType, double damage) {
        String key = normalize(enemyType);
        Stats stats = this.statsByMob.computeIfAbsent(key, ignored -> new Stats());
        stats.damageSamples++;
        stats.damageTaken += damage;
        capDamageSamples(stats);
    }

    public double getAverageDamageFrom(String enemyType) {
        Stats stats = this.statsByMob.get(normalize(enemyType));
        if (stats == null || stats.damageSamples == 0) {
            return 0.0D;
        }
        return stats.damageTaken / stats.damageSamples;
    }

    public double assessCombatReadiness(double healthPct, int foodLevel, boolean hasWeapon, boolean hasArmor) {
        double healthScore = clamp01(healthPct);
        double foodScore = clamp01(foodLevel / 20.0D);
        double weaponScore = hasWeapon ? 1.0D : 0.0D;
        double armorScore = hasArmor ? 1.0D : 0.0D;
        return (healthScore * READINESS_HEALTH_WEIGHT)
            + (foodScore * READINESS_FOOD_WEIGHT)
            + (weaponScore * READINESS_WEAPON_WEIGHT)
            + (armorScore * READINESS_ARMOR_WEIGHT);
    }

    public double estimateMatchupConfidence(String enemyType) {
        String key = normalize(enemyType);
        Stats stats = this.statsByMob.get(key);
        if (stats == null || stats.battles == 0) {
            return 0.5D;
        }
        double winRate = getWinRate(key);
        double damagePenalty = clamp01(getAverageDamageFrom(key) / AVERAGE_DAMAGE_NORMALIZER);
        double battleCoverage = clamp01(stats.battles / 5.0D);
        double confidence = (winRate * 0.7D) + ((1.0D - damagePenalty) * 0.3D);
        return 0.5D + ((confidence - 0.5D) * battleCoverage);
    }

    public double estimatePressurePenalty(String enemyType) {
        String key = normalize(enemyType);
        double lossPressure = 1.0D - getWinRate(key);
        double damagePressure = clamp01(getAverageDamageFrom(key) / AVERAGE_DAMAGE_NORMALIZER);
        return clamp01((lossPressure * 0.45D) + (damagePressure * 0.55D));
    }

    public double assessCombatReadinessFor(String enemyType, double healthPct, int foodLevel, boolean hasWeapon, boolean hasArmor) {
        double readiness = assessCombatReadiness(healthPct, foodLevel, hasWeapon, hasArmor);
        double matchupConfidence = estimateMatchupConfidence(enemyType);
        double pressurePenalty = estimatePressurePenalty(enemyType);
        double adjusted = readiness * (1.0D - (pressurePenalty * 0.2D));
        adjusted += matchupConfidence * MATCHUP_CONFIDENCE_WEIGHT;
        adjusted -= MATCHUP_CONFIDENCE_WEIGHT * 0.5D;
        return clamp01(adjusted);
    }

    private void capDamageSamples(Stats stats) {
        if (stats == null || stats.damageSamples <= MAX_DAMAGE_RECORDS_PER_ENEMY) {
            return;
        }
        double sampleRatio = (MAX_DAMAGE_RECORDS_PER_ENEMY - 1) / (double) MAX_DAMAGE_RECORDS_PER_ENEMY;
        stats.damageTaken *= sampleRatio;
        stats.damageSamples = MAX_DAMAGE_RECORDS_PER_ENEMY - 1;
    }

    private double clamp01(double value) {
        return Math.max(0.0D, Math.min(1.0D, value));
    }

    private static String normalize(String mobType) {
        return mobType == null || mobType.isBlank()
            ? "unknown"
            : mobType.trim().toLowerCase(java.util.Locale.ROOT);
    }

    public record CombatResult(String mobType, boolean won, int damageDealt, int damageTaken) {
    }

    private static final class Stats {
        int battles;
        int wins;
        int damageDealt;
        double damageTaken;
        int damageSamples;
    }
}
