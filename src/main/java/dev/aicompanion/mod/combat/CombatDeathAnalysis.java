package dev.aicompanion.mod.combat;

public final class CombatDeathAnalysis {
    public DeathReport analyze(String cause, String recentDamageType, boolean escapeReady, boolean totemAvailable) {
        String root = cause == null || cause.isBlank() ? recentDamageType : cause;
        String correction = totemAvailable ? "equip_totem" : escapeReady ? "retreat_earlier" : "reduce_exposure";
        boolean preventable = escapeReady || totemAvailable;
        return new DeathReport(root == null ? "unknown" : root, correction, preventable);
    }

    public record DeathReport(String rootCause, String correction, boolean preventable) {
    }
}
