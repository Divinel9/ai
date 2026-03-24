package dev.aicompanion.mod.gather;

final class UtilityPistonManager {
    private final UtilityPistonController utilityPistonController = new UtilityPistonController();

    String emitCode(boolean activated, int pushed) {
        return this.utilityPistonController.emitCode(activated, pushed);
    }
}
