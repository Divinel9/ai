package dev.aicompanion.mod.combat;

public final class CombatCriticalHitDetector {
    public CriticalHitResult detect(boolean airborne, boolean sprinting, boolean blinded, double fallDistance) {
        boolean critical = airborne && !sprinting && !blinded && fallDistance > 0.1D;
        double multiplier = critical ? 1.5D : 1.0D;
        String reason = critical ? "falling_strike" : airborne ? "invalid_air_state" : "grounded";
        return new CriticalHitResult(critical, multiplier, reason);
    }

    public record CriticalHitResult(boolean critical, double multiplier, String reason) {
    }
}
