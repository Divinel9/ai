package dev.aicompanion.mod.gather;

final class AnimalEnderPearlCollector {
    private final AnimalAdvancedCoordinator advancedCoordinator = new AnimalAdvancedCoordinator();

    String emitCode(int endermen, int pearls) {
        return this.advancedCoordinator.collectorCode("ender_pearl", pearls)
            + ":endermen=" + Math.max(0, endermen);
    }
}
