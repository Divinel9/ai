package dev.aicompanion.mod.gather;

import java.util.List;

final class UtilityFlowerPotPlacer {
    private final UtilityFlowerPotPlanner utilityFlowerPotPlanner = new UtilityFlowerPotPlanner();

    String emitCode(List<String> flowers, int pots) {
        return this.utilityFlowerPotPlanner.planDecoration(flowers, pots);
    }
}
