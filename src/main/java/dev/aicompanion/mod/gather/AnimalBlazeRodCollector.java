package dev.aicompanion.mod.gather;

final class AnimalBlazeRodCollector {
    private final AnimalAdvancedCoordinator advancedCoordinator = new AnimalAdvancedCoordinator();

    String emitCode(int blazes, int rods) {
        return this.advancedCoordinator.collectorCode("blaze_rod", rods)
            + ":blazes=" + Math.max(0, blazes);
    }
}
