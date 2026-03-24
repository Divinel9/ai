package dev.aicompanion.mod.combat;

public final class CombatMountedCombat {
    public MountedPlan plan(double mountSpeed, boolean reachWeapon, boolean rangedWeapon, boolean roughTerrain) {
        String mode = rangedWeapon ? "ride_by_shot" : reachWeapon ? "lance_pass" : "dismount_pressure";
        boolean stayMounted = mountSpeed >= 0.25D && !roughTerrain;
        double strikeWindow = stayMounted ? 0.7D : 0.3D;
        return new MountedPlan(mode, stayMounted, strikeWindow);
    }

    public record MountedPlan(String mode, boolean stayMounted, double strikeWindow) {
    }
}
