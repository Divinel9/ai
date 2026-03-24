package dev.aicompanion.mod.gather;

import java.util.List;

final class UtilityArmorStandPlacer {
    private final UtilityArmorStandDisplay utilityArmorStandDisplay = new UtilityArmorStandDisplay();

    String emitCode(List<String> armorSets, int standCount) {
        return this.utilityArmorStandDisplay.planDisplay(armorSets, standCount);
    }
}
