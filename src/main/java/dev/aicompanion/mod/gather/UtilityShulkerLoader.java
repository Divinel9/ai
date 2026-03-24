package dev.aicompanion.mod.gather;

final class UtilityShulkerLoader {
    String emitCode(String category, int boxes, int slotsFilled) {
        return "utility:shulker_loader:category=" + GatherStringSupport.normalize(category, "misc")
            + ":boxes=" + Math.max(0, boxes)
            + ":slots=" + Math.max(0, slotsFilled);
    }
}
