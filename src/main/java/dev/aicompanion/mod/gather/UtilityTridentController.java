package dev.aicompanion.mod.gather;

import java.util.List;

final class UtilityTridentController {
    private final UtilityTridentManager utilityTridentManager = new UtilityTridentManager();

    String emitCode(int durability, List<String> enchantments) {
        return this.utilityTridentManager.evaluateTrident(durability, enchantments);
    }
}
