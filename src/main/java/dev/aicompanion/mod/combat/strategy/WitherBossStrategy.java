package dev.aicompanion.mod.combat.strategy;

import net.minecraft.util.math.Vec3d;

public final class WitherBossStrategy {
    public static final double WITHER_PHASE2_HEALTH_RATIO = 0.5D;
    public static final double PHASE1_RANGED_DISTANCE = 12.0D;
    public static final double PHASE2_MELEE_DISTANCE = 3.5D;
    public static final double PHASE1_BACKOFF_BUFFER = 1.5D;
    public static final double SKULL_DODGE_OFFSET = 4.0D;
    public static final double WITHER_SKULL_ALERT_RANGE = 10.0D;
    public static final double LOW_HEALTH_SHIELD_RATIO = 0.4D;
    private static final double ZERO_VECTOR_EPSILON = 1.0E-4D;

    public WitherTacticalPlan analyze(
        double witherHealthRatio,
        double distanceToWither,
        int nearbySkulls,
        boolean canSeeWither,
        boolean hasRangedWeapon,
        boolean hasMeleeWeapon,
        boolean hasShield,
        double selfHealthRatio
    ) {
        double safeWitherHealthRatio = clampRatio(witherHealthRatio);
        double safeDistance = Math.max(0.0D, distanceToWither);
        int safeSkulls = Math.max(0, nearbySkulls);
        double safeSelfHealthRatio = clampRatio(selfHealthRatio);
        boolean phase2 = safeWitherHealthRatio <= WITHER_PHASE2_HEALTH_RATIO;
        boolean dodgeSkulls = safeSkulls > 0;
        boolean closeForMelee = phase2 && hasMeleeWeapon && safeDistance > PHASE2_MELEE_DISTANCE;
        boolean backOff = !phase2 && safeDistance < PHASE1_RANGED_DISTANCE - PHASE1_BACKOFF_BUFFER;
        boolean raiseShield = hasShield && (dodgeSkulls || (!phase2 && safeSelfHealthRatio <= LOW_HEALTH_SHIELD_RATIO));
        String preferredWeapon = selectPreferredWeapon(phase2, hasRangedWeapon, hasMeleeWeapon);
        double preferredDistance = phase2 && hasMeleeWeapon ? PHASE2_MELEE_DISTANCE : PHASE1_RANGED_DISTANCE;
        String summaryCode = dodgeSkulls
            ? "combat:wither:skull_dodge"
            : phase2 && hasMeleeWeapon
                ? "combat:wither:phase2:melee"
                : !phase2
                    ? "combat:wither:phase1:kite"
                    : "combat:wither:phase2:survive";
        return new WitherTacticalPlan(
            phase2 ? "boss.wither.phase2" : "boss.wither.phase1",
            phase2,
            dodgeSkulls,
            closeForMelee && canSeeWither,
            backOff,
            raiseShield,
            preferredDistance,
            preferredWeapon,
            (safeSkulls & 1) == 0,
            summaryCode
        );
    }

    public Vec3d chooseMovementTarget(Vec3d selfPos, Vec3d witherPos, Vec3d anchorPos, WitherTacticalPlan plan) {
        Vec3d self = selfPos == null ? Vec3d.ZERO : selfPos;
        Vec3d boss = witherPos == null ? self.add(0.0D, 0.0D, 1.0D) : witherPos;
        Vec3d anchor = anchorPos == null ? self : anchorPos;
        if (plan == null) {
            return boss;
        }

        Vec3d away = flatten(self.subtract(boss));
        if (away.lengthSquared() < ZERO_VECTOR_EPSILON) {
            away = flatten(anchor.subtract(boss));
        }
        if (away.lengthSquared() < ZERO_VECTOR_EPSILON) {
            away = new Vec3d(1.0D, 0.0D, 0.0D);
        }
        Vec3d normalizedAway = away.normalize();

        if (plan.dodgeSkulls()) {
            Vec3d strafe = new Vec3d(-normalizedAway.z, 0.0D, normalizedAway.x);
            if (plan.strafeLeft()) {
                strafe = strafe.multiply(-1.0D);
            }
            return self.add(strafe.multiply(SKULL_DODGE_OFFSET));
        }
        if (plan.backOff()) {
            return boss.add(normalizedAway.multiply(plan.preferredDistance()));
        }
        if (plan.closeForMelee()) {
            return boss.add(normalizedAway.multiply(plan.preferredDistance()));
        }
        return boss;
    }

    private static double clampRatio(double ratio) {
        return Math.max(0.0D, Math.min(1.0D, ratio));
    }

    private static String selectPreferredWeapon(boolean phase2, boolean hasRangedWeapon, boolean hasMeleeWeapon) {
        if (phase2) {
            if (hasMeleeWeapon) {
                return "sword";
            }
            if (hasRangedWeapon) {
                return "bow";
            }
            return "none";
        }
        if (hasRangedWeapon) {
            return "bow";
        }
        if (hasMeleeWeapon) {
            return "sword";
        }
        return "none";
    }

    private static Vec3d flatten(Vec3d vector) {
        return vector == null ? Vec3d.ZERO : new Vec3d(vector.x, 0.0D, vector.z);
    }

    public record WitherTacticalPlan(
        String phaseCode,
        boolean phase2,
        boolean dodgeSkulls,
        boolean closeForMelee,
        boolean backOff,
        boolean raiseShield,
        double preferredDistance,
        String preferredWeapon,
        boolean strafeLeft,
        String summaryCode
    ) {
    }
}
