package dev.aicompanion.mod.gather;

final class UtilityWindChargeController {
    String emitCode(int charges, int range, boolean maceCombo) {
        return "utility:wind_charge:charges=" + Math.max(0, charges)
            + ":range=" + Math.max(0, range)
            + ":mace_combo=" + maceCombo;
    }
}
