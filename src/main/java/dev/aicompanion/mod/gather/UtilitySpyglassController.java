package dev.aicompanion.mod.gather;

final class UtilitySpyglassController {
    String emitCode(String target, int distance, boolean steady) {
        return "utility:spyglass:target=" + GatherStringSupport.normalize(target, "horizon")
            + ":distance=" + Math.max(0, distance)
            + ":steady=" + steady;
    }
}
