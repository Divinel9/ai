package dev.aicompanion.mod.gather;

final class AnimalTamingController {
    private final AnimalAdvancedCoordinator advancedCoordinator = new AnimalAdvancedCoordinator();

    String emitCode(String animalId, int tameProgress, int sessions) {
        return this.advancedCoordinator.mountCode(animalId, "tame", tameProgress, sessions);
    }
}
