package dev.aicompanion.mod.gather;

final class UtilityCopperBulbManager {
    String emitCode(int bulbs, boolean waxed, int signal) {
        return "utility:copper_bulb:bulbs=" + Math.max(0, bulbs)
            + ":waxed=" + waxed
            + ":signal=" + Math.max(0, signal);
    }
}
