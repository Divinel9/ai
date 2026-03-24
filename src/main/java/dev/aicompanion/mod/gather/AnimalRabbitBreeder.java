package dev.aicompanion.mod.gather;

final class AnimalRabbitBreeder {
    private final AnimalAdvancedCoordinator advancedCoordinator = new AnimalAdvancedCoordinator();

    String emitCode(int rabbitCount, int breedingPairs, int ticks) {
        return this.advancedCoordinator.breedingCode("rabbit", rabbitCount, breedingPairs, 0, ticks);
    }
}
