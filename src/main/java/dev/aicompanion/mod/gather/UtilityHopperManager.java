package dev.aicompanion.mod.gather;

import net.minecraft.util.math.BlockPos;

final class UtilityHopperManager {
    static final int HOPPER_TRANSFER_SPEED = 8;
    static final int MAX_CHAIN_LENGTH = 10;
    static final int BLOCKED_CHECK_INTERVAL = 200;

    int checkFlow(int inputRate, int outputRate) {
        return Math.max(0, Math.min(inputRate, outputRate) * HOPPER_TRANSFER_SPEED);
    }

    boolean isJammed(int inputRate, int outputRate) {
        return Math.max(0, inputRate) > Math.max(0, outputRate) * 2;
    }

    int getOptimalChain(int itemsPerTick) {
        if (itemsPerTick <= 0) {
            return 1;
        }
        return Math.min(MAX_CHAIN_LENGTH, Math.max(1, (int) Math.ceil((double) itemsPerTick / (double) HOPPER_TRANSFER_SPEED)));
    }

    String designPipeline(BlockPos source, BlockPos destination, int length) {
        BlockPos start = source == null ? BlockPos.ORIGIN : source;
        BlockPos end = destination == null ? BlockPos.ORIGIN : destination;
        return "utility:hopper_pipeline:from="
            + start.getX() + "," + start.getY() + "," + start.getZ()
            + ":to="
            + end.getX() + "," + end.getY() + "," + end.getZ()
            + ":length="
            + Math.max(0, length)
            + ":speed="
            + HOPPER_TRANSFER_SPEED;
    }

    String emitCode(int throughput, boolean jammed) {
        return "utility:hopper:throughput="
            + Math.max(0, throughput)
            + ":jammed="
            + jammed;
    }
}
