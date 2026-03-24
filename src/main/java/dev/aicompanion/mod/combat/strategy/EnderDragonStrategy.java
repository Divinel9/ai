package dev.aicompanion.mod.combat.strategy;

import net.minecraft.entity.boss.dragon.phase.PhaseType;
import net.minecraft.util.math.Vec3d;

public final class EnderDragonStrategy {
    public static final double LANDING_MELEE_DISTANCE = 4.0D;
    public static final double FLIGHT_TRACK_DISTANCE = 12.0D;
    public static final double CRYSTAL_BREAK_DISTANCE = 3.5D;
    private static final double ZERO_VECTOR_EPSILON = 1.0E-4D;

    public DragonTacticalPlan analyze(
        PhaseType<?> phaseType,
        boolean sittingOrHovering,
        double distanceToDragon,
        int visibleCrystals,
        boolean canSeeDragon,
        boolean hasRangedWeapon,
        boolean hasMeleeWeapon
    ) {
        boolean landingWindow = isLandingWindow(phaseType, sittingOrHovering);
        boolean prioritizeCrystals = Math.max(0, visibleCrystals) > 0 && !landingWindow;
        boolean closeForMelee = landingWindow && hasMeleeWeapon && distanceToDragon > LANDING_MELEE_DISTANCE;
        String preferredWeapon = selectPreferredWeapon(prioritizeCrystals, landingWindow, hasRangedWeapon, hasMeleeWeapon);
        double preferredDistance = prioritizeCrystals
            ? CRYSTAL_BREAK_DISTANCE
            : landingWindow
                ? LANDING_MELEE_DISTANCE
                : FLIGHT_TRACK_DISTANCE;
        String summaryCode = prioritizeCrystals
            ? "combat:dragon:crystal_priority"
            : landingWindow
                ? "combat:dragon:landing_attack"
                : "combat:dragon:flight_track";
        return new DragonTacticalPlan(
            phaseCode(phaseType, landingWindow),
            landingWindow,
            prioritizeCrystals,
            closeForMelee,
            !landingWindow,
            preferredDistance,
            preferredWeapon,
            summaryCode
        );
    }

    public Vec3d chooseMovementTarget(Vec3d selfPos, Vec3d dragonPos, Vec3d crystalPos, DragonTacticalPlan plan) {
        Vec3d self = selfPos == null ? Vec3d.ZERO : selfPos;
        Vec3d dragon = dragonPos == null ? self.add(0.0D, 0.0D, 1.0D) : dragonPos;
        if (plan == null) {
            return dragon;
        }
        if (plan.prioritizeCrystals() && crystalPos != null) {
            return crystalPos;
        }
        Vec3d away = flatten(self.subtract(dragon));
        if (away.lengthSquared() < ZERO_VECTOR_EPSILON) {
            away = new Vec3d(1.0D, 0.0D, 0.0D);
        }
        Vec3d horizontalOffset = away.normalize().multiply(plan.preferredDistance());
        if (plan.landingWindow()) {
            return dragon.add(horizontalOffset);
        }
        return new Vec3d(dragon.x + horizontalOffset.x, self.y, dragon.z + horizontalOffset.z);
    }

    public boolean isLandingWindow(PhaseType<?> phaseType, boolean sittingOrHovering) {
        if (sittingOrHovering) {
            return true;
        }
        return phaseType == PhaseType.LANDING
            || phaseType == PhaseType.LANDING_APPROACH
            || phaseType == PhaseType.SITTING_ATTACKING
            || phaseType == PhaseType.SITTING_SCANNING
            || phaseType == PhaseType.SITTING_FLAMING
            || phaseType == PhaseType.HOVER;
    }

    private static String selectPreferredWeapon(
        boolean prioritizeCrystals,
        boolean landingWindow,
        boolean hasRangedWeapon,
        boolean hasMeleeWeapon
    ) {
        if (prioritizeCrystals || landingWindow) {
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

    private static String phaseCode(PhaseType<?> phaseType, boolean landingWindow) {
        if (landingWindow) {
            return "boss.dragon.landing";
        }
        if (phaseType == PhaseType.CHARGING_PLAYER) {
            return "boss.dragon.charge";
        }
        if (phaseType == PhaseType.STRAFE_PLAYER) {
            return "boss.dragon.strafe";
        }
        return "boss.dragon.flight";
    }

    private static Vec3d flatten(Vec3d vector) {
        return vector == null ? Vec3d.ZERO : new Vec3d(vector.x, 0.0D, vector.z);
    }

    public record DragonTacticalPlan(
        String phaseCode,
        boolean landingWindow,
        boolean prioritizeCrystals,
        boolean closeForMelee,
        boolean trackFlight,
        double preferredDistance,
        String preferredWeapon,
        String summaryCode
    ) {
    }
}
