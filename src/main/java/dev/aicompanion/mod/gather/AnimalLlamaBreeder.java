package dev.aicompanion.mod.gather;

final class AnimalLlamaBreeder {
    private final AnimalAdvancedCoordinator advancedCoordinator = new AnimalAdvancedCoordinator();

    String emitCode(int llamaCount, int breedingPairs, int ticks) {
        return this.advancedCoordinator.breedingCode("llama", llamaCount, breedingPairs, 0, ticks);
    }
}
