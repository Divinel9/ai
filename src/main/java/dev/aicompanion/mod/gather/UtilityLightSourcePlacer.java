package dev.aicompanion.mod.gather;

final class UtilityLightSourcePlacer {
    private final UtilityAdvancedCoordinator advancedCoordinator = new UtilityAdvancedCoordinator();

    String emitCode(int lightLevel, int area, boolean waterproof) {
        return this.advancedCoordinator.lightCode(lightLevel, area, waterproof);
    }
}
