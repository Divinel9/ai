package dev.aicompanion.mod.gather;

final class AnimalNameTagManager {
    private final AnimalAdvancedCoordinator advancedCoordinator = new AnimalAdvancedCoordinator();

    String emitCode(String animalId, String name) {
        return this.advancedCoordinator.nameCode(animalId, name);
    }
}
