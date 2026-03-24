package dev.aicompanion.mod.gather;

final class AnimalTurtleScuteCollector {
    private final AnimalAdvancedCoordinator advancedCoordinator = new AnimalAdvancedCoordinator();

    String emitCode(int turtles, int scutes) {
        return this.advancedCoordinator.collectorCode("scute", scutes)
            + ":turtles=" + Math.max(0, turtles);
    }
}
