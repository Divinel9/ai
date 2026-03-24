package dev.aicompanion.mod.gather;

final class UtilityGoatHornPlayer {
    String emitCode(String horn, int listeners, boolean raid) {
        return "utility:goat_horn:horn=" + GatherStringSupport.normalize(horn, "ponder")
            + ":listeners=" + Math.max(0, listeners)
            + ":raid=" + raid;
    }
}
