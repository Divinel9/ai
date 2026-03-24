package dev.aicompanion.mod.combat.strategy;

import java.util.List;
import net.minecraft.util.math.BlockPos;

public final class DefensiveStrategy {
    static final int SHIELD_DISTANCE_FROM_PLAYER = 2;
    static final int SHIELD_TIMING_TICKS = 5;
    static final int RETREAT_PATH_LENGTH = 15;
    static final double RETREAT_HEALTH_THRESHOLD = 0.25D;
    static final int SHIELD_ENEMY_THRESHOLD = 4;
    static final double REENGAGE_HEALTH_THRESHOLD = 0.6D;
    public static final double SHIELD_RAISE_DISTANCE = 4.0D;
    public static final int SHIELD_BLOCK_DURATION_TICKS = 15;
    public static final int COUNTER_ATTACK_WINDOW_TICKS = 10;
    private static final ThreatPressureAnalyzer PRESSURE_ANALYZER = new ThreatPressureAnalyzer();

    public BlockPos getShieldPosition(BlockPos playerPos, BlockPos threatPos) {
        if (playerPos == null || threatPos == null) {
            return BlockPos.ORIGIN;
        }
        int dx = Integer.compare(threatPos.getX() - playerPos.getX(), 0);
        int dz = Integer.compare(threatPos.getZ() - playerPos.getZ(), 0);
        return playerPos.add(dx * SHIELD_DISTANCE_FROM_PLAYER, 0, dz * SHIELD_DISTANCE_FROM_PLAYER);
    }

    public DefenseAction getDefenseAction(double healthPercent, int enemyCount) {
        return getDefenseAction(healthPercent, enemyCount, "", 1, 1);
    }

    public DefenseAction getDefenseAction(double healthPercent, int enemyCount, String primaryThreatType, int sameTypeCount, int sameFamilyCount) {
        ThreatPressureAnalyzer.ThreatPressureProfile profile =
            PRESSURE_ANALYZER.analyze(primaryThreatType, sameTypeCount, sameFamilyCount, SHIELD_RAISE_DISTANCE);
        if (healthPercent < RETREAT_HEALTH_THRESHOLD) {
            return DefenseAction.RETREAT;
        }
        if (profile.demandsLongRetreat() && healthPercent < 0.5D) {
            return DefenseAction.RETREAT;
        }
        if (profile.needsCover() && enemyCount >= 2) {
            return DefenseAction.SHIELD_UP;
        }
        if (enemyCount >= SHIELD_ENEMY_THRESHOLD) {
            return DefenseAction.SHIELD_UP;
        }
        return DefenseAction.HOLD_LINE;
    }

    public boolean shouldRaiseShield(int enemyAttackWindupTicks) {
        return enemyAttackWindupTicks <= SHIELD_TIMING_TICKS;
    }

    public boolean shouldRaiseShield(double distanceToEnemy, boolean enemyIsAttacking) {
        return enemyIsAttacking && distanceToEnemy <= SHIELD_RAISE_DISTANCE;
    }

    public int calculateCounterAttackWindow(long shieldBlockTick, long currentTick) {
        long elapsed = currentTick - shieldBlockTick;
        if (elapsed < 0L || elapsed > COUNTER_ATTACK_WINDOW_TICKS) {
            return 0;
        }
        return (int) (COUNTER_ATTACK_WINDOW_TICKS - elapsed);
    }

    public List<BlockPos> getRetreatPath(BlockPos currentPos, BlockPos threatPos) {
        BlockPos origin = currentPos == null ? BlockPos.ORIGIN : currentPos;
        BlockPos threat = threatPos == null ? origin : threatPos;
        int dx = Integer.compare(origin.getX() - threat.getX(), 0);
        int dz = Integer.compare(origin.getZ() - threat.getZ(), 0);
        BlockPos mid = origin.add(dx * (RETREAT_PATH_LENGTH / 2), 0, dz * (RETREAT_PATH_LENGTH / 2));
        BlockPos end = origin.add(dx * RETREAT_PATH_LENGTH, 0, dz * RETREAT_PATH_LENGTH);
        return List.of(origin, mid, end);
    }

    public boolean shouldReengage(double healthPercent, boolean recovered) {
        return recovered && healthPercent >= REENGAGE_HEALTH_THRESHOLD;
    }

    public BlockPos getProtectAllyPosition(BlockPos allyPos, BlockPos threatPos) {
        return getProtectAllyPosition(allyPos, threatPos, "");
    }

    public BlockPos getProtectAllyPosition(BlockPos allyPos, BlockPos threatPos, String primaryThreatType) {
        if (allyPos == null || threatPos == null) {
            return BlockPos.ORIGIN;
        }
        ThreatPressureAnalyzer.ThreatPressureProfile profile =
            PRESSURE_ANALYZER.analyze(primaryThreatType, 1, 1, Math.sqrt(allyPos.getSquaredDistance(threatPos)));
        if (ThreatPressureAnalyzer.POSTURE_RANGED.equals(profile.posture()) || ThreatPressureAnalyzer.POSTURE_CASTER.equals(profile.posture())) {
            int dx = Integer.compare(threatPos.getX() - allyPos.getX(), 0);
            int dz = Integer.compare(threatPos.getZ() - allyPos.getZ(), 0);
            return allyPos.add(-dz * SHIELD_DISTANCE_FROM_PLAYER, 0, dx * SHIELD_DISTANCE_FROM_PLAYER);
        }
        int dx = Integer.compare(allyPos.getX() - threatPos.getX(), 0);
        int dz = Integer.compare(allyPos.getZ() - threatPos.getZ(), 0);
        return allyPos.add(dx * SHIELD_DISTANCE_FROM_PLAYER, 0, dz * SHIELD_DISTANCE_FROM_PLAYER);
    }

    public enum DefenseAction {
        SHIELD_UP,
        RETREAT,
        HOLD_LINE
    }
}
