package dev.aicompanion.mod.combat.strategy;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

public final class TeamCombatStrategy {
    public static final double FLANK_ANGLE_DEGREES = 90.0D;
    public static final double FLANK_DISTANCE = 4.0D;
    public static final double COORDINATED_ATTACK_RANGE = 4.0D;
    public static final double TANK_DISTANCE = 3.0D;
    public static final double RANGED_DISTANCE = 12.0D;
    static final int FLANKING_OFFSET_BLOCKS = 3;
    private static final float PLAYER_PROTECT_HEALTH = 0.35F;
    private static final int CROWD_ENEMY_COUNT = 4;
    private static final String ROLE_TANK = "TANK";
    private static final String ROLE_SUPPORT = "SUPPORT";
    private static final String ROLE_RANGED = "RANGED";

    public BlockPos getFlankingPosition(BlockPos playerPos, BlockPos targetPos) {
        if (playerPos == null || targetPos == null) {
            return BlockPos.ORIGIN;
        }
        int dx = Integer.compare(targetPos.getX() - playerPos.getX(), 0);
        int dz = Integer.compare(targetPos.getZ() - playerPos.getZ(), 0);
        return targetPos.add(dx * FLANKING_OFFSET_BLOCKS, 0, dz * FLANKING_OFFSET_BLOCKS);
    }

    public Vec3d calculateFlankPosition(Vec3d targetPos, Vec3d playerPos) {
        Vec3d target = targetPos == null ? Vec3d.ZERO : targetPos;
        Vec3d player = playerPos == null ? Vec3d.ZERO : playerPos;
        Vec3d rawDirection = target.subtract(player);
        Vec3d direction = new Vec3d(rawDirection.x, 0.0D, rawDirection.z);
        if (direction.lengthSquared() < 1.0E-6D) {
            direction = new Vec3d(1.0D, 0.0D, 0.0D);
        } else {
            direction = direction.normalize();
        }
        Vec3d flank = new Vec3d(-direction.z, 0.0D, direction.x);
        return target.add(flank.multiply(FLANK_DISTANCE));
    }

    public boolean isCoordinatedAttackReady(double playerDistanceToTarget, double companionDistanceToTarget) {
        return playerDistanceToTarget <= COORDINATED_ATTACK_RANGE
            && companionDistanceToTarget <= COORDINATED_ATTACK_RANGE;
    }

    public BossRolePlan assignBossRoles(boolean hasRanged, boolean hasTank) {
        String tankRole = hasTank ? "boss.role.tank" : "boss.role.flex_front";
        String damageRole = hasRanged ? "boss.role.ranged_dps" : "boss.role.melee_dps";
        String supportRole = hasTank && hasRanged ? "boss.role.healer" : "boss.role.support";
        return new BossRolePlan(tankRole, damageRole, supportRole, TANK_DISTANCE, hasRanged ? RANGED_DISTANCE : FLANK_DISTANCE);
    }

    public String selectRole(boolean playerEngaged, float playerHealth, int enemyCount) {
        if (playerHealth <= PLAYER_PROTECT_HEALTH) {
            return ROLE_SUPPORT;
        }
        if (enemyCount >= CROWD_ENEMY_COUNT) {
            return ROLE_TANK;
        }
        if (playerEngaged) {
            return ROLE_SUPPORT;
        }
        return ROLE_RANGED;
    }

    public record BossRolePlan(String tankRole, String damageRole, String supportRole, double tankDistance, double rangedDistance) {
    }
}
