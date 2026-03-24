package dev.aicompanion.mod.gather;

import java.util.Map;

final class UtilityChestSorter {
    private final UtilityAdvancedCoordinator advancedCoordinator = new UtilityAdvancedCoordinator();

    String emitCode(Map<String, Integer> items) {
        return this.advancedCoordinator.chestCode(items);
    }
}
