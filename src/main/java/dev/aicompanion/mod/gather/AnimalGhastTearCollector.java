package dev.aicompanion.mod.gather;

final class AnimalGhastTearCollector {
    private final AnimalAdvancedCoordinator advancedCoordinator = new AnimalAdvancedCoordinator();

    String emitCode(int ghasts, int tears) {
        return this.advancedCoordinator.collectorCode("ghast_tear", tears)
            + ":ghasts=" + Math.max(0, ghasts);
    }
}
