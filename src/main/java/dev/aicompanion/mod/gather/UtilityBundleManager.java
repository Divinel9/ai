package dev.aicompanion.mod.gather;

final class UtilityBundleManager {
    String emitCode(String itemType, int count, int bundles) {
        return "utility:bundle:item=" + GatherStringSupport.normalize(itemType, "item")
            + ":count=" + Math.max(0, count)
            + ":bundles=" + Math.max(0, bundles);
    }
}
