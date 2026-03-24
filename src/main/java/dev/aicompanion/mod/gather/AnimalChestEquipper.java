package dev.aicompanion.mod.gather;

final class AnimalChestEquipper {
    String emitCode(String animalId, int tameProgress, int slots) {
        return "animal:chest:id=" + GatherStringSupport.normalize(animalId, "animal")
            + ":tame=" + Math.max(0, tameProgress)
            + ":slots=" + Math.max(0, slots)
            + ":ready=" + (tameProgress >= 50);
    }
}
