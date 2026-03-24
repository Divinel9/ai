package dev.aicompanion.mod.combat.strategy;

import net.minecraft.util.math.Vec3d;

public final class WardenStrategy {
    public static final double WARDEN_SAFE_DISTANCE = 18.0D;
    public static final double WARDEN_SONIC_DODGE_DISTANCE = 24.0D;
    public static final double DARKNESS_CLEANSE_HEALTH_RATIO = 0.65D;
    public static final int WARDEN_HIGH_ANGER = 80;
    private static final double ZERO_VECTOR_EPSILON = 1.0E-4D;

    public WardenTacticalPlan analyze(
        double distanceToWarden,
        int angerLevel,
        boolean darknessActive,
        boolean sonicCharging,
        boolean hasRangedWeapon,
        boolean hasMilkBucket,
        double selfHealthRatio
    ) {
        double safeDistance = Math.max(0.0D, distanceToWarden);
        int safeAnger = Math.max(0, angerLevel);
        double safeHealthRatio = Math.max(0.0D, Math.min(1.0D, selfHealthRatio));
        boolean evadeSonic = sonicCharging || safeDistance <= EvasionStrategy.WARDEN_SONIC_RANGE;
        boolean cleanseDarkness = darknessActive && hasMilkBucket && safeHealthRatio <= DARKNESS_CLEANSE_HEALTH_RATIO;
        boolean hardRetreat = safeAnger >= WARDEN_HIGH_ANGER || safeDistance < WARDEN_SAFE_DISTANCE || safeHealthRatio <= 0.5D;
        boolean sneak = safeAnger > 0 || safeDistance <= WARDEN_SAFE_DISTANCE;
        double preferredDistance = evadeSonic || hardRetreat ? WARDEN_SONIC_DODGE_DISTANCE : WARDEN_SAFE_DISTANCE;
        String preferredWeapon = hasRangedWeapon ? "bow" : "none";
        String summaryCode = evadeSonic
            ? "combat:warden:sonic_evade"
            : cleanseDarkness
                ? "combat:warden:darkness_retreat"
                : sneak
                    ? "combat:warden:sneak"
                    : "combat:warden:kite";
        return new WardenTacticalPlan(
            evadeSonic,
            cleanseDarkness,
            hardRetreat,
            sneak,
            preferredDistance,
            preferredWeapon,
            summaryCode
        );
    }

    public Vec3d chooseMovementTarget(Vec3d selfPos, Vec3d wardenPos, WardenTacticalPlan plan) {
        Vec3d self = selfPos == null ? Vec3d.ZERO : selfPos;
        Vec3d warden = wardenPos == null ? self.add(0.0D, 0.0D, 1.0D) : wardenPos;
        if (plan == null) {
            return self;
        }
        Vec3d away = new Vec3d(self.x - warden.x, 0.0D, self.z - warden.z);
        if (away.lengthSquared() < ZERO_VECTOR_EPSILON) {
            away = new Vec3d(1.0D, 0.0D, 0.0D);
        }
        Vec3d normalizedAway = away.normalize();
        if (plan.evadeSonic()) {
            Vec3d strafe = new Vec3d(-normalizedAway.z, 0.0D, normalizedAway.x);
            return self.add(normalizedAway.multiply(4.0D)).add(strafe.multiply(3.0D));
        }
        return warden.add(normalizedAway.multiply(plan.preferredDistance()));
    }

    public record WardenTacticalPlan(
        boolean evadeSonic,
        boolean cleanseDarkness,
        boolean hardRetreat,
        boolean sneak,
        double preferredDistance,
        String preferredWeapon,
        String summaryCode
    ) {
    }
}
