package dev.aicompanion.mod.gather;

final class FarmingSeaPickleFarm {
    String emitCode(int clusters, int waterBlocks, int coralBlocks) {
        return "farm:sea_pickle:clusters=" + Math.max(0, clusters)
            + ":water=" + Math.max(0, waterBlocks)
            + ":coral=" + Math.max(0, coralBlocks);
    }
}
