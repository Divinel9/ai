package dev.aicompanion.mod.gather;

final class AnimalStringCollector {
    private final AnimalAdvancedCoordinator advancedCoordinator = new AnimalAdvancedCoordinator();

    String emitCode(int spiders, int stringCount) {
        return this.advancedCoordinator.collectorCode("string", stringCount)
            + ":spiders=" + Math.max(0, spiders);
    }
}
