package dev.aicompanion.mod.gather;

final class AnimalMeatProcessor {
    String emitCode(String animalType, int rawCount, boolean smokerReady) {
        return "animal:meat:type=" + GatherStringSupport.normalize(animalType, "animal")
            + ":raw=" + Math.max(0, rawCount)
            + ":smoker=" + smokerReady
            + ":action=" + (smokerReady ? "cook" : "salt");
    }
}
