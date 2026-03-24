package dev.aicompanion.mod.gather;

final class AnimalNameRegistry {
    private final AnimalNamingSystem animalNamingSystem = new AnimalNamingSystem();

    void register(String animalId, String name) {
        this.animalNamingSystem.assignName(animalId, name);
    }

    String emitCode(String animalId) {
        return this.animalNamingSystem.emitCode(animalId);
    }
}
