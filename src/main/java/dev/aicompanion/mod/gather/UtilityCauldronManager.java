package dev.aicompanion.mod.gather;

final class UtilityCauldronManager {
    String emitCode(String fluid, int level, boolean potionReady) {
        return "utility:cauldron:fluid=" + GatherStringSupport.normalize(fluid, "water")
            + ":level=" + Math.max(0, level)
            + ":potion=" + potionReady;
    }
}
