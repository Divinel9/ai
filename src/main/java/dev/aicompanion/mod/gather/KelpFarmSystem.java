package dev.aicompanion.mod.gather;

public final class KelpFarmSystem {
    public String emitCode(int waterDepth, int harvest) {
        return "farm:kelp:water_depth=" + waterDepth + ":harvest=" + harvest;
    }
}
