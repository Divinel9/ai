package dev.aicompanion.mod.gather;

final class UtilityComposerController {
    private final UtilityComposterEfficiency utilityComposterEfficiency = new UtilityComposterEfficiency();

    String emitCode(String itemType, int quantity) {
        return this.utilityComposterEfficiency.emitCode(itemType, this.utilityComposterEfficiency.calculateEfficiency(itemType, quantity));
    }
}
