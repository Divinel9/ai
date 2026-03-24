package dev.aicompanion.mod.gather;

final class AnimalPhantomMembraneCollector {
    private final AnimalAdvancedCoordinator advancedCoordinator = new AnimalAdvancedCoordinator();

    String emitCode(int phantoms, int membranes) {
        return this.advancedCoordinator.collectorCode("phantom_membrane", membranes)
            + ":phantoms=" + Math.max(0, phantoms);
    }
}
