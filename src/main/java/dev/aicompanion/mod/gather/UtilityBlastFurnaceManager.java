package dev.aicompanion.mod.gather;

final class UtilityBlastFurnaceManager {
    String emitCode(String ore, int count, boolean fuel) {
        return "utility:blast_furnace:ore=" + GatherStringSupport.normalize(ore, "ore")
            + ":count=" + Math.max(0, count)
            + ":fuel=" + fuel;
    }
}
