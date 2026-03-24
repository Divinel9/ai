package dev.aicompanion.mod.observation.threat;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.List;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.mob.SkeletonEntity;
import net.minecraft.entity.mob.ZombieEntity;

public final class CombatThreatScorer {
    public static final int THREAT_CRITICAL_THRESHOLD = 80;
    private static final int RUN_INTERVAL = 10;
    private static final int OFFSET = 6;

    public int calculateThreatScore(CompanionEntity companion, List<LivingEntity> hostiles) {
        if (companion == null || hostiles == null || hostiles.isEmpty()) {
            return 0;
        }
        double healthRatio = companion.getMaxHealth() <= 0.0D ? 1.0D : companion.getHealth() / companion.getMaxHealth();
        List<ThreatSample> samples = hostiles.stream()
            .filter(hostile -> hostile != null && hostile.isAlive())
            .map(hostile -> new ThreatSample(companion.squaredDistanceTo(hostile), hostileWeight(hostile)))
            .toList();
        return calculateThreatScore(healthRatio, samples);
    }

    static int calculateThreatScore(double healthRatio, List<ThreatSample> samples) {
        if (samples == null || samples.isEmpty()) {
            return 0;
        }
        int countScore = Math.min(40, samples.size() * 12);
        int proximityScore = samples.stream()
            .mapToInt(sample -> sample.distanceSquared() <= 9.0D ? 20 : sample.distanceSquared() <= 36.0D ? 12 : 6)
            .max()
            .orElse(0);
        int typeScore = Math.min(30, samples.stream().mapToInt(ThreatSample::weight).sum());
        int healthPenalty = healthRatio < 0.25D ? 20 : healthRatio < 0.5D ? 12 : healthRatio < 0.75D ? 6 : 0;
        return Math.max(0, Math.min(100, countScore + proximityScore + typeScore + healthPenalty));
    }

    private static int hostileWeight(LivingEntity hostile) {
        if (hostile instanceof CreeperEntity) {
            return 12;
        }
        if (hostile instanceof SkeletonEntity) {
            return 10;
        }
        if (hostile instanceof ZombieEntity) {
            return 8;
        }
        return hostile instanceof HostileEntity ? 9 : 5;
    }

    record ThreatSample(double distanceSquared, int weight) {}

    public double estimateWinChance(int threatScore, double healthRatio, int allyCount) {
        double threatFactor = Math.max(0.0D, Math.min(1.0D, threatScore / 100.0D));
        double allyBonus = Math.min(0.3D, Math.max(0, allyCount) * 0.1D);
        double chance = healthRatio + allyBonus - (threatFactor * 0.8D);
        return Math.max(0.0D, Math.min(1.0D, chance));
    }

    public boolean shouldRun(long tick) {
        return Math.floorMod(tick - OFFSET, RUN_INTERVAL) == 0L;
    }
}
