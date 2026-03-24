package dev.aicompanion.mod.gather.environment;

public final class OceanMonumentBehavior {
    private OceanMonumentBehavior() {
    }

    public static String adaptToMonument(boolean hasWaterBreathing, boolean hasDepthStrider) {
        if (!hasWaterBreathing) {
            return "env:monument:need_water_breathing";
        }
        return hasDepthStrider ? "env:monument:action=advance_fast" : "env:monument:action=advance_careful";
    }
}
