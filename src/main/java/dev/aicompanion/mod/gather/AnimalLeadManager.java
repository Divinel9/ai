package dev.aicompanion.mod.gather;

final class AnimalLeadManager {
    String emitCode(String animalType, int leads, int followers) {
        return "animal:lead:type=" + GatherStringSupport.normalize(animalType, "animal")
            + ":leads=" + Math.max(0, leads)
            + ":followers=" + Math.max(0, followers)
            + ":status=" + (followers > leads ? "shortage" : "stable");
    }
}
