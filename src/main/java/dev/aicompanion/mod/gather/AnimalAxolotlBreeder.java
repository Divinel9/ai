package dev.aicompanion.mod.gather;

final class AnimalAxolotlBreeder {
    private final AnimalAdvancedCoordinator advancedCoordinator = new AnimalAdvancedCoordinator();

    String emitCode(int axolotlCount, int breedingPairs, int ticks) {
        return this.advancedCoordinator.breedingCode("axolotl", axolotlCount, breedingPairs, 0, ticks);
    }
}
