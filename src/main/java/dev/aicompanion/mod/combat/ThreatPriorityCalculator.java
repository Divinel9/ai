package dev.aicompanion.mod.combat;

import dev.aicompanion.mod.dialogue.RegistryLexicon;
import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.Comparator;
import java.util.List;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.entity.mob.MobEntity;

public final class ThreatPriorityCalculator {
    private static final int CREEPER_BASE_SCORE = 100;
    private static final int RANGED_BASE_SCORE = 60;
    private static final int MELEE_BASE_SCORE = 30;
    private static final double DISTANCE_WEIGHT = 3.0D;
    private static final double LOW_HEALTH_BONUS_MULTIPLIER = 20.0D;
    private static final double WITHER_EXPLOSION_RADIUS = 7.0D;
    private static final double WITHER_EXPLOSION_MAX_DMG = 49.0D;

    private ThreatPriorityCalculator() {
    }

    public static int computeScore(MobEntity mob, CompanionEntity companion) {
        if (mob == null) {
            return 0;
        }
        int score = baseThreatScore(CombatController.hostileTypeKeyForTest(mob));
        if (companion != null) {
            score += distanceBonus(companion.distanceTo(mob));
            score += lowHealthBonus(safeHealthRatio(mob));
        }
        if (mob instanceof CreeperEntity creeper && creeper.isIgnited()) {
            score += 25;
        }
        return score;
    }

    public static List<MobEntity> rankByThreat(List<MobEntity> mobs, CompanionEntity companion) {
        if (mobs == null || mobs.isEmpty()) {
            return List.of();
        }
        return mobs.stream()
            .sorted(Comparator.comparingInt((MobEntity mob) -> computeScore(mob, companion)).reversed())
            .toList();
    }

    static int baseThreatScore(String hostileType) {
        if (hostileType == null || hostileType.isBlank()) {
            return 0;
        }
        if (hostileType.contains("creeper")) {
            return CREEPER_BASE_SCORE;
        }
        if (RegistryLexicon.isRangedHostile(hostileType)) {
            return RANGED_BASE_SCORE;
        }
        return MELEE_BASE_SCORE;
    }

    static int computeScoreForTest(String hostileType, double distance, float healthRatio) {
        return baseThreatScore(hostileType) + distanceBonus(distance) + lowHealthBonus(healthRatio);
    }

    private static int distanceBonus(double distance) {
        return (int) Math.max(0.0D, 20.0D - distance * DISTANCE_WEIGHT);
    }

    private static int lowHealthBonus(float healthRatio) {
        return (int) Math.max(0.0D, (1.0F - healthRatio) * LOW_HEALTH_BONUS_MULTIPLIER);
    }

    private static float safeHealthRatio(MobEntity mob) {
        return mob.getMaxHealth() <= 0.0F ? 1.0F : mob.getHealth() / mob.getMaxHealth();
    }

    public static double calculateWitherExplosionThreat(double distance) {
        if (distance >= WITHER_EXPLOSION_RADIUS) {
            return 0.0D;
        }
        double ratio = 1.0D - (Math.max(0.0D, distance) / WITHER_EXPLOSION_RADIUS);
        return WITHER_EXPLOSION_MAX_DMG * ratio;
    }
}
