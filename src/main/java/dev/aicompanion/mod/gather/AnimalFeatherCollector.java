package dev.aicompanion.mod.gather;

final class AnimalFeatherCollector {
    private final AnimalAdvancedCoordinator advancedCoordinator = new AnimalAdvancedCoordinator();

    String emitCode(int chickens, int feathers) {
        return this.advancedCoordinator.collectorCode("feather", feathers)
            + ":chickens=" + Math.max(0, chickens);
    }
}
