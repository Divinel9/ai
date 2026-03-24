package dev.aicompanion.mod.gather;

final class FarmingSpaceOptimizer {
    String emitCode(int fieldArea, int walkways, int waterSources) {
        int normalizedArea = Math.max(0, fieldArea);
        int efficiency = normalizedArea == 0 ? 0 : Math.max(0, Math.min(100, 100 - Math.max(0, walkways) * 8 + Math.max(0, waterSources) * 5));
        return "farm:space_optimize:area=" + normalizedArea
            + ":walkways=" + Math.max(0, walkways)
            + ":water=" + Math.max(0, waterSources)
            + ":efficiency=" + efficiency;
    }
}
