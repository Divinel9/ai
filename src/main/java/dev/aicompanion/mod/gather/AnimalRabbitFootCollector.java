package dev.aicompanion.mod.gather;

final class AnimalRabbitFootCollector {
    private final AnimalAdvancedCoordinator advancedCoordinator = new AnimalAdvancedCoordinator();

    String emitCode(int rabbits, int feet) {
        return this.advancedCoordinator.collectorCode("rabbit_foot", feet)
            + ":rabbits=" + Math.max(0, rabbits);
    }
}
