package dev.aicompanion.mod.gather;

final class UtilityDispenserManager {
    private final UtilityDispenserController utilityDispenserController = new UtilityDispenserController();

    String emitCode(String itemType, int loaded, boolean needsRefill) {
        return this.utilityDispenserController.emitCode(needsRefill ? "refill" : itemType, loaded);
    }
}
