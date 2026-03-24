package dev.aicompanion.mod.gather;

final class AnimalDonkeyBreeder {
    private final AnimalAdvancedCoordinator advancedCoordinator = new AnimalAdvancedCoordinator();

    String emitCode(int donkeyCount, int breedingPairs, int ticks) {
        return this.advancedCoordinator.breedingCode("donkey", donkeyCount, breedingPairs, 0, ticks);
    }
}
