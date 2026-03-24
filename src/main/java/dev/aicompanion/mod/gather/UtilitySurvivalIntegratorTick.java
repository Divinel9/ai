package dev.aicompanion.mod.gather;

import java.util.Map;
import net.minecraft.server.world.ServerWorld;

final class UtilitySurvivalIntegratorTick {
    static final int SURVIVAL_INTEGRATOR_INTERVAL = 10;

    String tick(long currentTick, ServerWorld world, double health, int foodLevel) {
        boolean run = Math.floorMod(currentTick, SURVIVAL_INTEGRATOR_INTERVAL) == 0L;
        UtilityFoodStockTarget foodStockTarget = new UtilityFoodStockTarget();
        UtilitySurvivalHostileProtocol hostileProtocol = new UtilitySurvivalHostileProtocol();
        UtilitySurvivalArmorAlert armorAlert = new UtilitySurvivalArmorAlert();
        String food = foodStockTarget.monitorFoodReserve(java.util.Map.of("bread", Math.max(0, foodLevel)));
        String hostile = hostileProtocol.activateProtocol("mixed", health <= 8.0D ? 3 : 0, health);
        String armor = armorAlert.checkArmorStatus(java.util.Map.of("chestplate", health <= 6.0D ? 8 : 40));
        return "survival:integrator:run=" + run
            + ":food=" + food
            + ":hostile=" + hostile
            + ":armor=" + armor;
    }

    String tick(long currentTick, ServerWorld world, double health, int foodLevel, String context, int failureCount) {
        boolean run = Math.floorMod(currentTick, SURVIVAL_INTEGRATOR_INTERVAL) == 0L;
        UtilityFoodStockTarget foodStockTarget = new UtilityFoodStockTarget();
        UtilitySurvivalHostileProtocol hostileProtocol = new UtilitySurvivalHostileProtocol();
        UtilitySurvivalArmorAlert armorAlert = new UtilitySurvivalArmorAlert();
        String food = foodStockTarget.monitorFoodReserve(Map.of("bread", Math.max(0, foodLevel)));
        String hostile = hostileProtocol.activateProtocol("mixed", health <= 8.0D ? 3 : 0, health);
        String armor = armorAlert.checkArmorStatus(Map.of("chestplate", health <= 6.0D ? 8 : 40));
        String normalizedContext = normalize(context);
        return "survival:integrator:run=" + run
            + ":food=" + food
            + ":hostile=" + hostile
            + ":armor=" + armor
            + ":pressure=" + Math.max(0, failureCount)
            + ":mode=" + integratorMode(normalizedContext, run)
            + ":focus=" + integratorFocus(normalizedContext);
    }

    private String integratorMode(String context, boolean run) {
        if (containsAny(context, "critical", "unsafe", "danger")) {
            return "urgent";
        }
        if (containsAny(context, "failure", "failed", "error", "missing")) {
            return "recover";
        }
        return run ? "tick" : "idle";
    }

    private String integratorFocus(String context) {
        if (containsAny(context, "night", "sleep", "bed")) {
            return "sleep";
        }
        if (containsAny(context, "food", "hunger", "brew")) {
            return "sustain";
        }
        return "survival";
    }

    private boolean containsAny(String value, String... needles) {
        if (value == null || value.isBlank() || needles == null || needles.length == 0) {
            return false;
        }
        for (String needle : needles) {
            if (needle != null && !needle.isBlank() && value.contains(needle)) {
                return true;
            }
        }
        return false;
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "survival" : value.toLowerCase(java.util.Locale.ROOT);
    }
}
