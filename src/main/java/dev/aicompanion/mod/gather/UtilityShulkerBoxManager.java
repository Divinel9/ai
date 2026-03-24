package dev.aicompanion.mod.gather;

final class UtilityShulkerBoxManager {
    String emitCode(String category, int boxes, boolean dyed) {
        return "utility:shulker:category=" + (category == null || category.isBlank() ? "storage" : category.toLowerCase(java.util.Locale.ROOT))
            + ":boxes=" + Math.max(0, boxes)
            + ":dyed=" + dyed;
    }
}
