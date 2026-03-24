package dev.aicompanion.mod.gather.environment;

public final class EndCityBehavior {
    public static final int SHULKER_SCAN_RADIUS = 16;

    private EndCityBehavior() {
    }

    public static String adaptToEndCity(boolean hasElytra) {
        return hasElytra ? "env:end_city:action=shield_then_glide:scan=" + SHULKER_SCAN_RADIUS : "env:end_city:action=shield_then_climb:scan=" + SHULKER_SCAN_RADIUS;
    }
}
