package dev.aicompanion.mod.combat.strategy;

import net.minecraft.util.math.Vec3d;

public final class ElderGuardianStrategy {
    public static final double UNDERWATER_KITE_DISTANCE = 8.0D;
    public static final double SURFACE_ESCAPE_VERTICAL = 8.0D;
    public static final double LOW_AIR_RATIO = 0.35D;

    public ElderGuardianTacticalPlan analyze(
        boolean miningFatigue,
        boolean submerged,
        boolean lowAir,
        boolean hasMilkBucket,
        boolean hasWaterBreathing,
        boolean hasRangedWeapon,
        double selfHealthRatio
    ) {
        double safeHealthRatio = Math.max(0.0D, Math.min(1.0D, selfHealthRatio));
        boolean cleanseFatigue = miningFatigue && hasMilkBucket;
        boolean surfaceReset = submerged && (lowAir || (!hasWaterBreathing && safeHealthRatio <= 0.6D));
        boolean underwaterEngage = submerged && !surfaceReset;
        double preferredDistance = underwaterEngage ? UNDERWATER_KITE_DISTANCE : 6.0D;
        String preferredWeapon = hasRangedWeapon ? "bow" : "sword";
        String summaryCode = cleanseFatigue
            ? "combat:elder_guardian:milk_cleanse"
            : surfaceReset
                ? "combat:elder_guardian:surface_reset"
                : underwaterEngage
                    ? "combat:elder_guardian:underwater_kite"
                    : "combat:elder_guardian:engage";
        return new ElderGuardianTacticalPlan(
            cleanseFatigue,
            surfaceReset,
            underwaterEngage,
            preferredDistance,
            preferredWeapon,
            summaryCode
        );
    }

    public Vec3d chooseMovementTarget(Vec3d selfPos, Vec3d guardianPos, ElderGuardianTacticalPlan plan) {
        Vec3d self = selfPos == null ? Vec3d.ZERO : selfPos;
        Vec3d guardian = guardianPos == null ? self.add(0.0D, 0.0D, 1.0D) : guardianPos;
        if (plan == null) {
            return guardian;
        }
        if (plan.surfaceReset()) {
            return self.add(0.0D, SURFACE_ESCAPE_VERTICAL, 0.0D);
        }
        Vec3d away = new Vec3d(self.x - guardian.x, 0.0D, self.z - guardian.z);
        if (away.lengthSquared() < 1.0E-4D) {
            away = new Vec3d(1.0D, 0.0D, 0.0D);
        }
        return guardian.add(away.normalize().multiply(plan.preferredDistance()));
    }

    public record ElderGuardianTacticalPlan(
        boolean cleanseFatigue,
        boolean surfaceReset,
        boolean underwaterEngage,
        double preferredDistance,
        String preferredWeapon,
        String summaryCode
    ) {
    }
}
