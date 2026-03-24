package dev.aicompanion.mod.combat.strategy;

import net.minecraft.util.math.Vec3d;

public final class MobSpecificStrategy {
    public static final double CREEPER_SAFE_DISTANCE = 7.0D;
    public static final double CHARGED_CREEPER_SAFE_DISTANCE = 10.0D;
    public static final double CREEPER_FLEE_DISTANCE = 3.0D;
    public static final double STRAFE_DISTANCE = 2.0D;
    public static final int STRAFE_INTERVAL_TICKS = 15;
    public static final double SKELETON_ATTACK_RANGE = 15.0D;
    public static final double ENDERMAN_GAZE_AVOIDANCE_DISTANCE = 16.0D;
    public static final boolean ENDERMAN_LOOK_AGGRO = true;
    public static final double WITHER_EFFECT_HEALTH_THRESHOLD = 0.5D;
    public static final double WARDEN_SAFE_DISTANCE = 16.0D;
    public static final double WARDEN_SNEAK_RANGE = 24.0D;
    public static final double ENDERMAN_LOOK_AVOID_ANGLE = 0.5D;
    public static final double WITHER_SKELETON_PRIORITY = 8.0D;
    public static final double SMITE_VS_WITHER_BONUS = 2.5D;
    private static final int LEGACY_CREEPER_SAFE_DISTANCE = 8;
    private static final String CREEPER_PREFERRED_WEAPON = "bow";
    private static final double ENDERMAN_LOOK_PITCH_MIN = 45.0D;
    private static final int WITHER_SKELETON_ATTACK_DISTANCE = 3;
    private static final int BOSS_SAFE_DISTANCE = 12;
    private static final int BOSS_HIT_AND_RUN_INTERVAL = 40;

    public Strategy getCreeperStrategy() {
        return new Strategy(LEGACY_CREEPER_SAFE_DISTANCE, CREEPER_PREFERRED_WEAPON, 0.0D, false);
    }

    public Strategy getEndermanStrategy() {
        return new Strategy(2, "sword", ENDERMAN_LOOK_PITCH_MIN, false);
    }

    public Strategy getWitherSkeletonStrategy() {
        return new Strategy(WITHER_SKELETON_ATTACK_DISTANCE, "shield", 0.0D, true);
    }

    public Strategy getBossStrategy(String bossType) {
        return new Strategy(BOSS_SAFE_DISTANCE, "bow", 0.0D, false, BOSS_HIT_AND_RUN_INTERVAL);
    }

    public BossStrategyProfile getWardenStrategy() {
        return new BossStrategyProfile("combat.boss.warden.stealth", WARDEN_SAFE_DISTANCE, WARDEN_SNEAK_RANGE, true, true, "none");
    }

    public String handleCreeperThreat(double distanceToCreeper, boolean creeperIsCharged) {
        double safeDistance = creeperIsCharged ? CHARGED_CREEPER_SAFE_DISTANCE : CREEPER_SAFE_DISTANCE;
        if (distanceToCreeper <= CREEPER_FLEE_DISTANCE) {
            return "combat.creeper:flee";
        }
        if (distanceToCreeper < safeDistance) {
            return "combat.creeper:back_off";
        }
        return "combat.creeper:hold";
    }

    public String calculateStrafeDirection(Vec3d skeletonPos, Vec3d currentPos) {
        Vec3d skeleton = skeletonPos == null ? Vec3d.ZERO : skeletonPos;
        Vec3d current = currentPos == null ? Vec3d.ZERO : currentPos;
        double dx = current.x - skeleton.x;
        double dz = current.z - skeleton.z;
        if (dx * dx + dz * dz < 1.0E-6D) {
            return "strafe.left";
        }
        return dz >= 0.0D ? "strafe.left" : "strafe.right";
    }

    public boolean shouldAvoidEndermanGaze(String entityType, double distance) {
        return entityType != null
            && entityType.toLowerCase().contains("enderman")
            && distance <= ENDERMAN_GAZE_AVOIDANCE_DISTANCE;
    }

    public String handleWitherSkeletonThreat(boolean hasMilkBucket, double healthPct) {
        if (!hasMilkBucket && healthPct <= WITHER_EFFECT_HEALTH_THRESHOLD) {
            return "combat.wither_skeleton:retreat";
        }
        if (hasMilkBucket && healthPct <= WITHER_EFFECT_HEALTH_THRESHOLD) {
            return "combat.wither_skeleton:use_milk";
        }
        return "combat.wither_skeleton:shield";
    }

    public BossStrategyProfile getWitherSkeletonFarmStrategy() {
        return new BossStrategyProfile("combat.wither_skeleton.farm", WITHER_SKELETON_PRIORITY, WITHER_SKELETON_ATTACK_DISTANCE, false, false, "sword");
    }

    public String avoidEndermanDuringDragon() {
        return "combat.dragon.enderman_avoid";
    }

    public String getBossWeakness(String bossType) {
        String normalized = bossType == null ? "" : bossType.toLowerCase();
        if (normalized.contains("wither")) {
            return "combat.boss_weakness:smite=" + SMITE_VS_WITHER_BONUS;
        }
        if (normalized.contains("dragon")) {
            return "combat.boss_weakness:sharpness";
        }
        if (normalized.contains("warden")) {
            return "combat.boss_weakness:avoid_direct";
        }
        return "combat.boss_weakness:none";
    }

    public record Strategy(int distance, String preferredWeapon, double minLookPitch, boolean shield, int intervalTicks) {
        public Strategy(int distance, String preferredWeapon, double minLookPitch, boolean shield) {
            this(distance, preferredWeapon, minLookPitch, shield, 0);
        }
    }

    public record BossStrategyProfile(
        String statusCode,
        double safeDistance,
        double engageDistance,
        boolean avoidDirectCombat,
        boolean sneak,
        String preferredWeapon
    ) {
    }
}
