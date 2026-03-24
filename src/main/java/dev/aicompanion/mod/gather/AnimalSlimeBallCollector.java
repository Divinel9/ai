package dev.aicompanion.mod.gather;

final class AnimalSlimeBallCollector {
    private final AnimalAdvancedCoordinator advancedCoordinator = new AnimalAdvancedCoordinator();

    String emitCode(int slimes, int balls) {
        return this.advancedCoordinator.collectorCode("slime_ball", balls)
            + ":slimes=" + Math.max(0, slimes);
    }
}
