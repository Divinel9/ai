package dev.aicompanion.mod.combat.strategy;

import java.util.Comparator;
import java.util.List;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;

public final class TargetPrioritizer {
    static final int PRIORITY_LOW_HEALTH_BONUS = 10;
    public static final double WEIGHT_DISTANCE = 0.3D;
    public static final double WEIGHT_THREAT = 0.4D;
    public static final double WEIGHT_HEALTH = 0.15D;
    public static final double WEIGHT_PLAYER_TARGET = 0.15D;
    public static final double WEIGHT_PRESSURE = 0.2D;
    public static final double WEIGHT_MATCHUP = 0.1D;
    public static final double PLAYER_TARGETING_BONUS = 50.0D;
    private static final double LOW_PLAYER_HEALTH_BONUS = 25.0D;
    private static final double PLAYER_ENGAGED_BONUS = 15.0D;
    private static final double MAX_TRACKED_DISTANCE = 32.0D;
    private static final double MAX_TRACKED_DAMAGE = 20.0D;
    private static final ThreatPressureAnalyzer PRESSURE_ANALYZER = new ThreatPressureAnalyzer();

    public List<LivingEntity> prioritizeTargets(List<LivingEntity> enemies) {
        if (enemies == null) {
            return List.of();
        }
        return enemies.stream()
            .sorted(Comparator.comparingDouble((LivingEntity entity) -> {
                double healthPct = entity.getMaxHealth() <= 0.0F ? 1.0D : entity.getHealth() / entity.getMaxHealth();
                return calculateTargetScore(entity.getType().toString(), 0.0D, healthPct, false);
            }).reversed())
            .toList();
    }

    public double calculateTargetScore(String entityType, double distance, double healthPct, boolean isTargetingPlayer) {
        return calculateTargetScore(entityType, distance, healthPct, isTargetingPlayer, 1, 1, 0.5D, 0.5D, 0.0D);
    }

    public double calculateTargetScore(
        String entityType,
        double distance,
        double healthPct,
        boolean isTargetingPlayer,
        int sameTypeCount,
        int sameFamilyCount,
        double combatReadiness,
        double matchupConfidence,
        double averageDamage
    ) {
        String normalized = entityType == null ? "" : entityType.toLowerCase();
        double threat = threatWeight(normalized);
        double distanceScore = Math.max(0.0D, 1.0D - Math.min(distance, MAX_TRACKED_DISTANCE) / MAX_TRACKED_DISTANCE);
        double healthScore = Math.max(0.0D, 1.0D - healthPct);
        double playerTargetScore = isTargetingPlayer ? 1.0D : 0.0D;
        ThreatPressureAnalyzer.ThreatPressureProfile profile = PRESSURE_ANALYZER.analyze(
            normalized,
            sameTypeCount,
            sameFamilyCount,
            distance,
            combatReadiness,
            matchupConfidence,
            averageDamage
        );
        double pressureScore = Math.max(0.0D, Math.min(1.0D, profile.intensity() / 10.0D));
        double matchupScore = ((1.0D - Math.max(0.0D, Math.min(1.0D, matchupConfidence))) * 0.6D)
            + (Math.max(0.0D, Math.min(1.0D, averageDamage / MAX_TRACKED_DAMAGE)) * 0.4D);
        double base = (distanceScore * WEIGHT_DISTANCE)
            + (threat * WEIGHT_THREAT)
            + (healthScore * WEIGHT_HEALTH)
            + (playerTargetScore * WEIGHT_PLAYER_TARGET)
            + (pressureScore * WEIGHT_PRESSURE)
            + (matchupScore * WEIGHT_MATCHUP);
        if (profile.demandsLongRetreat()) {
            base += 0.08D;
        }
        if (profile.needsCover()) {
            base += 0.05D;
        }
        return boostPlayerTargetingEnemy(base * 100.0D, isTargetingPlayer);
    }

    public double calculateContextualScore(
        String entityType,
        double distance,
        double healthPct,
        boolean isTargetingPlayer,
        int sameTypeCount,
        int sameFamilyCount,
        CombatStatsTracker tracker,
        double combatReadiness
    ) {
        CombatStatsTracker resolvedTracker = tracker == null ? new CombatStatsTracker() : tracker;
        return calculateTargetScore(
            entityType,
            distance,
            healthPct,
            isTargetingPlayer,
            sameTypeCount,
            sameFamilyCount,
            combatReadiness,
            resolvedTracker.estimateMatchupConfidence(entityType),
            resolvedTracker.getAverageDamageFrom(entityType)
        );
    }

    public double boostPlayerTargetingEnemy(double baseScore, boolean isTargetingPlayer) {
        return isTargetingPlayer ? baseScore + PLAYER_TARGETING_BONUS : baseScore;
    }

    public <T extends LivingEntity> List<T> prioritize(List<T> targets, float playerHealth, boolean playerEngaged) {
        if (targets == null) {
            return List.of();
        }
        return targets.stream()
            .sorted(Comparator.comparingDouble((LivingEntity entity) -> contextualScore(entity, playerHealth, playerEngaged)).reversed())
            .map(entity -> (T) entity)
            .toList();
    }

    public static final double CRYSTAL_PRIORITY_WEIGHT = 10.0D;
    public static final double CAGED_CRYSTAL_EXTRA = 5.0D;

    public List<Entity> prioritizeEndCrystals(List<Entity> entities) {
        if (entities == null) {
            return List.of();
        }
        return entities.stream()
            .sorted(Comparator.comparingDouble(this::scoreBossTarget).reversed())
            .toList();
    }

    private double threatWeight(String entityType) {
        if (entityType.contains("creeper") || entityType.contains("wither") || entityType.contains("warden")) {
            return 1.0D;
        }
        if (entityType.contains("skeleton") || entityType.contains("witch") || entityType.contains("pillager")) {
            return 0.8D;
        }
        return 0.5D;
    }

    private double scoreBossTarget(Entity entity) {
        if (entity == null) {
            return 0.0D;
        }
        String typeKey = entity.getType().toString().toLowerCase();
        if (typeKey.contains("end_crystal")) {
            double score = CRYSTAL_PRIORITY_WEIGHT;
            String name = entity.getName().getString().toLowerCase();
            if (name.contains("caged") || name.contains("iron_bar")) {
                score += CAGED_CRYSTAL_EXTRA;
            }
            return score;
        }
        return threatWeight(typeKey);
    }

    private double contextualScore(LivingEntity entity, float playerHealth, boolean playerEngaged) {
        if (entity == null) {
            return 0.0D;
        }
        double healthPct = entity.getMaxHealth() <= 0.0F ? 1.0D : entity.getHealth() / entity.getMaxHealth();
        double score = calculateTargetScore(entity.getType().toString(), 0.0D, healthPct, playerEngaged);
        if (playerHealth <= 0.35F) {
            score += LOW_PLAYER_HEALTH_BONUS;
        }
        if (playerEngaged) {
            score += PLAYER_ENGAGED_BONUS;
        }
        return score;
    }
}
