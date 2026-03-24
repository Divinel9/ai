package dev.aicompanion.mod.gather;

final class UtilityDropperManager {
    String emitCode(String itemType, int loaded, int targets) {
        return "utility:dropper:item=" + GatherStringSupport.normalize(itemType, "item")
            + ":loaded=" + Math.max(0, loaded)
            + ":targets=" + Math.max(0, targets);
    }
}
