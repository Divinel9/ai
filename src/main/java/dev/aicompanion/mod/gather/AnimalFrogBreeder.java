package dev.aicompanion.mod.gather;

final class AnimalFrogBreeder {
    private final AnimalAdvancedCoordinator advancedCoordinator = new AnimalAdvancedCoordinator();

    String emitCode(int frogCount, int breedingPairs, int ticks) {
        return this.advancedCoordinator.breedingCode("frog", frogCount, breedingPairs, 0, ticks);
    }
}
