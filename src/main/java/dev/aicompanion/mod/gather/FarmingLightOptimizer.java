package dev.aicompanion.mod.gather;

final class FarmingLightOptimizer {
    String emitCode(int darkSpots, int torchSpacing, int fieldArea) {
        int torches = Math.max(0, darkSpots) == 0 ? 0 : Math.max(1, (int) Math.ceil(Math.max(0, fieldArea) / (double) Math.max(1, torchSpacing * torchSpacing)));
        return "farm:light_optimize:dark_spots=" + Math.max(0, darkSpots)
            + ":torches=" + torches
            + ":spacing=" + Math.max(1, torchSpacing)
            + ":field=" + Math.max(0, fieldArea);
    }
}
