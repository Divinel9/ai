package dev.aicompanion.mod.gather;

import java.util.List;

final class UtilityGrindstoneController {
    private final UtilityGrindstoneEvaluator utilityGrindstoneEvaluator = new UtilityGrindstoneEvaluator();

    String emitCode(String itemType, List<String> enchantments) {
        return this.utilityGrindstoneEvaluator.evaluateDisenchant(itemType, enchantments);
    }
}
