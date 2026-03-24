package dev.aicompanion.mod.combat.strategy;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

public final class CombatRetreatPlanner {
    public static final int MAX_DANGER_ZONES = 50;
    public static final int DANGER_ZONE_RADIUS = 5;
    public static final double RETREAT_DISTANCE = 15.0D;
    public static final double RETREAT_HEALTH_THRESHOLD = 0.25D;
    public static final int RETREAT_ENEMY_OVERWHELMING = 4;
    public static final long DANGER_ZONE_EXPIRY_TICKS = 6000L;
    public static final double COVER_BIAS_DISTANCE = 6.0D;
    public static final double LONG_RETREAT_DISTANCE_BONUS = 8.0D;
    private static final ThreatPressureAnalyzer PRESSURE_ANALYZER = new ThreatPressureAnalyzer();

    private final Deque<DangerZone> dangerZones = new ArrayDeque<>();

    public void recordDangerZone(BlockPos position, String reason) {
        recordDangerZone(position, reason, 0L);
    }

    public void recordDangerZone(BlockPos position, String reason, long tick) {
        if (position == null) {
            return;
        }
        this.dangerZones.addLast(new DangerZone(position.toImmutable(), reason == null ? "combat.danger" : reason, tick));
        while (this.dangerZones.size() > MAX_DANGER_ZONES) {
            this.dangerZones.removeFirst();
        }
    }

    public List<DangerZone> getDangerZones() {
        return List.copyOf(this.dangerZones);
    }

    public Vec3d calculateRetreatDirection(BlockPos current, List<BlockPos> externalDangerZones, BlockPos playerPos) {
        return calculateRetreatDirection(current, externalDangerZones, playerPos, "", 1, 1);
    }

    public Vec3d calculateRetreatDirection(
        BlockPos current,
        List<BlockPos> externalDangerZones,
        BlockPos playerPos,
        String primaryThreatType,
        int sameTypeCount,
        int sameFamilyCount
    ) {
        Vec3d currentVec = current == null ? Vec3d.ZERO : Vec3d.ofCenter(current);
        Vec3d awayFromDanger = Vec3d.ZERO;
        List<BlockPos> allDangerZones = new ArrayList<>();
        for (DangerZone zone : this.dangerZones) {
            allDangerZones.add(zone.position());
        }
        if (externalDangerZones != null) {
            allDangerZones.addAll(externalDangerZones);
        }
        for (BlockPos danger : allDangerZones) {
            Vec3d dangerVec = Vec3d.ofCenter(danger);
            Vec3d delta = currentVec.subtract(dangerVec);
            double length = delta.length();
            if (length > 1.0E-6D && length <= DANGER_ZONE_RADIUS * 3.0D) {
                awayFromDanger = awayFromDanger.add(delta.normalize().multiply((DANGER_ZONE_RADIUS * 3.0D) - length + 1.0D));
            }
        }
        Vec3d towardPlayer = playerPos == null ? Vec3d.ZERO : Vec3d.ofCenter(playerPos).subtract(currentVec);
        Vec3d direction = awayFromDanger.add(towardPlayer.lengthSquared() > 1.0E-6D ? towardPlayer.normalize() : Vec3d.ZERO);
        BlockPos nearestDanger = allDangerZones.stream()
            .min(java.util.Comparator.comparingDouble(danger -> Vec3d.ofCenter(danger).squaredDistanceTo(currentVec)))
            .orElse(null);
        double nearestDistance = nearestDanger == null ? RETREAT_DISTANCE : Math.sqrt(currentVec.squaredDistanceTo(Vec3d.ofCenter(nearestDanger)));
        ThreatPressureAnalyzer.ThreatPressureProfile profile =
            PRESSURE_ANALYZER.analyze(primaryThreatType, sameTypeCount, sameFamilyCount, nearestDistance);
        if (profile.needsCover() && nearestDanger != null) {
            Vec3d threatAxis = Vec3d.ofCenter(nearestDanger).subtract(currentVec);
            if (threatAxis.lengthSquared() > 1.0E-6D) {
                Vec3d lateral = new Vec3d(-threatAxis.z, 0.0D, threatAxis.x).normalize();
                direction = direction.add(lateral.multiply(COVER_BIAS_DISTANCE));
            }
        }
        if (direction.lengthSquared() < 1.0E-6D) {
            direction = new Vec3d(-1.0D, 0.0D, 0.0D);
        } else {
            direction = direction.normalize();
        }
        double retreatDistance = RETREAT_DISTANCE + (profile.demandsLongRetreat() ? LONG_RETREAT_DISTANCE_BONUS : 0.0D);
        return currentVec.add(direction.multiply(retreatDistance));
    }

    public boolean shouldRetreat(double healthPct, int enemyCount, boolean hasHealingItems) {
        return shouldRetreat(healthPct, enemyCount, hasHealingItems, "", 1, 1);
    }

    public boolean shouldRetreat(
        double healthPct,
        int enemyCount,
        boolean hasHealingItems,
        String primaryThreatType,
        int sameTypeCount,
        int sameFamilyCount
    ) {
        ThreatPressureAnalyzer.ThreatPressureProfile profile =
            PRESSURE_ANALYZER.analyze(primaryThreatType, sameTypeCount, sameFamilyCount, RETREAT_DISTANCE);
        if (healthPct <= RETREAT_HEALTH_THRESHOLD) {
            return !hasHealingItems || enemyCount >= 2;
        }
        if (profile.demandsLongRetreat() && healthPct <= 0.5D) {
            return true;
        }
        if (profile.needsCover() && enemyCount >= 2 && !hasHealingItems) {
            return true;
        }
        return enemyCount >= RETREAT_ENEMY_OVERWHELMING;
    }

    public void expireDangerZones(long currentTick) {
        while (!this.dangerZones.isEmpty()) {
            DangerZone first = this.dangerZones.peekFirst();
            if (first == null || currentTick - first.recordedTick() < DANGER_ZONE_EXPIRY_TICKS) {
                break;
            }
            this.dangerZones.removeFirst();
        }
    }

    public record DangerZone(BlockPos position, String reason, long recordedTick) {
    }
}
