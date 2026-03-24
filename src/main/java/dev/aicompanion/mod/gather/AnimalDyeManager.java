package dev.aicompanion.mod.gather;

final class AnimalDyeManager {
    String emitCode(String sheepId, String color, int count) {
        return "animal:dye:id=" + GatherStringSupport.normalize(sheepId, "sheep")
            + ":color=" + GatherStringSupport.normalize(color, "white")
            + ":count=" + Math.max(0, count);
    }
}
