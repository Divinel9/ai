package dev.aicompanion.mod.gather;

final class AnimalInkSacCollector {
    private final AnimalAdvancedCoordinator advancedCoordinator = new AnimalAdvancedCoordinator();

    String emitCode(int squids, int inkSacs) {
        return this.advancedCoordinator.collectorCode("ink_sac", inkSacs)
            + ":squids=" + Math.max(0, squids);
    }
}
