package dev.aicompanion.mod.gather;

final class AnimalGunpowderCollector {
    private final AnimalAdvancedCoordinator advancedCoordinator = new AnimalAdvancedCoordinator();

    String emitCode(int creepers, int gunpowder) {
        return this.advancedCoordinator.collectorCode("gunpowder", gunpowder)
            + ":creepers=" + Math.max(0, creepers);
    }
}
