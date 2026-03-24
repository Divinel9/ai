package dev.aicompanion.mod.gather;

final class AnimalRidingTrainer {
    private final AnimalAdvancedCoordinator advancedCoordinator = new AnimalAdvancedCoordinator();

    String emitCode(String animalId, int tameProgress, int sessions) {
        return this.advancedCoordinator.mountCode(animalId, "ride", tameProgress, sessions);
    }
}
