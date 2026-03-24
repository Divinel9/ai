package dev.aicompanion.mod.gather;

final class UtilityFireChargeShooter {
    String emitCode(int charges, int range, boolean dispenserMounted) {
        return "utility:fire_charge:charges=" + Math.max(0, charges)
            + ":range=" + Math.max(0, range)
            + ":dispenser=" + dispenserMounted;
    }
}
