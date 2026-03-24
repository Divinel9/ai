package dev.aicompanion.mod.gather;

final class AnimalHorseBreeder {
    private final AnimalAdvancedCoordinator advancedCoordinator = new AnimalAdvancedCoordinator();

    String emitCode(int horseCount, int breedingPairs, int ticks) {
        return this.advancedCoordinator.breedingCode("horse", horseCount, breedingPairs, 0, ticks);
    }
}
