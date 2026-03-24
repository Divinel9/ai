package dev.aicompanion.mod.gather;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;

final class FarmingSoilRecovery {
    static final long SOIL_RECOVERY_TICKS = 24000L;
    private final java.util.Map<net.minecraft.util.math.BlockPos, Long> recoveryTimers = new java.util.LinkedHashMap<>();

    int needsRecovery(BlockState state) {
        if (state == null) {
            return 0;
        }
        return state.isOf(Blocks.FARMLAND) ? 0 : 1;
    }

    void startRecoveryTimer(net.minecraft.util.math.BlockPos pos, long currentTick) {
        if (pos == null) {
            return;
        }
        this.recoveryTimers.put(pos.toImmutable(), Math.max(0L, currentTick));
    }

    boolean isRecovered(net.minecraft.util.math.BlockPos pos, long currentTick) {
        if (pos == null) {
            return true;
        }
        long startedAt = this.recoveryTimers.getOrDefault(pos, Long.MIN_VALUE);
        if (startedAt == Long.MIN_VALUE) {
            return true;
        }
        return Math.max(0L, currentTick) - startedAt >= SOIL_RECOVERY_TICKS;
    }

    String emitCode(int retillCount) {
        return "farm:soil_recovery:retill=" + Math.max(0, retillCount);
    }
}
