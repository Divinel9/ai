package dev.aicompanion.mod.gather;

final class UtilityBarrelManager {
    String emitCode(String category, int barrels, int filled) {
        return "utility:barrel:category=" + GatherStringSupport.normalize(category, "misc")
            + ":barrels=" + Math.max(0, barrels)
            + ":filled=" + Math.max(0, filled);
    }
}
