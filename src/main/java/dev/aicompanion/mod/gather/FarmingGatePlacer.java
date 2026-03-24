package dev.aicompanion.mod.gather;

final class FarmingGatePlacer {
    String emitCode(int gates, String orientation) {
        return "farm:gate_placer:gates=" + Math.max(0, gates)
            + ":orientation=" + GatherStringSupport.normalize(orientation, "north")
            + ":flow=" + (gates > 1 ? "multi" : "single");
    }
}
