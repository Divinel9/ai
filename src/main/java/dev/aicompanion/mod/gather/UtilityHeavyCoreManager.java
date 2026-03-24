package dev.aicompanion.mod.gather;

final class UtilityHeavyCoreManager {
    String emitCode(int cores, boolean maceReady, boolean stored) {
        return "utility:heavy_core:cores=" + Math.max(0, cores)
            + ":mace=" + maceReady
            + ":stored=" + stored;
    }
}
