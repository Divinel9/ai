package dev.aicompanion.mod.gather;

import java.util.Map;

final class UtilityFuelManager {
    private final FuelEfficiencyManager fuelEfficiencyManager = new FuelEfficiencyManager();

    String emitCode(Map<String, Integer> fuels, int smeltCount) {
        return this.fuelEfficiencyManager.selectOptimalFuel(fuels, smeltCount);
    }
}
