package dev.aicompanion.mod.gather;

final class AnimalSaddleEquipper {
    private final AnimalAdvancedCoordinator advancedCoordinator = new AnimalAdvancedCoordinator();

    String emitCode(String animalId, int tameProgress, int sessions, boolean hasSaddle) {
        return this.advancedCoordinator.mountCode(animalId, "saddle", tameProgress, sessions)
            + ":saddle=" + hasSaddle;
    }
}
