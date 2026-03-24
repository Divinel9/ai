package dev.aicompanion.mod.combat;

public final class CombatWeaponDurabilityAlert {
    public DurabilityWarning evaluate(double durabilityRatio, boolean backupWeaponAvailable) {
        String level = durabilityRatio <= 0.1D ? "critical" : durabilityRatio <= 0.25D ? "warning" : "stable";
        boolean swapNeeded = durabilityRatio <= 0.25D && backupWeaponAvailable;
        return new DurabilityWarning(level, swapNeeded, durabilityRatio);
    }

    public record DurabilityWarning(String level, boolean swapNeeded, double durabilityRatio) {
    }
}
