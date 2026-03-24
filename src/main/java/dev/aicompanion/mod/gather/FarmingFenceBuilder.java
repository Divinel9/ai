package dev.aicompanion.mod.gather;

final class FarmingFenceBuilder {
    String emitCode(int perimeter, int repairedSections) {
        return "farm:fence_builder:perimeter=" + Math.max(0, perimeter)
            + ":repaired=" + Math.max(0, repairedSections)
            + ":stable=" + (Math.max(0, repairedSections) <= Math.max(0, perimeter) / 4);
    }
}
