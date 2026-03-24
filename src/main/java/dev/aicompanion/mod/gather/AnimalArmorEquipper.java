package dev.aicompanion.mod.gather;

final class AnimalArmorEquipper {
    private final AnimalAdvancedCoordinator advancedCoordinator = new AnimalAdvancedCoordinator();

    String emitCode(String animalId, int tameProgress, int sessions, String armorType) {
        return this.advancedCoordinator.mountCode(animalId, "armor", tameProgress, sessions)
            + ":armor=" + GatherStringSupport.normalize(armorType, "horse_armor");
    }
}
