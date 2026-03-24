package dev.aicompanion.mod.gather;

import java.util.Locale;
import java.util.Map;

final class FarmingWeedRemover {
    int countWeeds(Map<BlockPosKey, String> blockStates) {
        if (blockStates == null || blockStates.isEmpty()) {
            return 0;
        }
        return (int) blockStates.values().stream().filter(FarmingTaskController::isAnomalousBlockOnFarmland).count();
    }

    String emitCode(int count) {
        return "farm:weed_removed:count=" + Math.max(0, count);
    }

    record BlockPosKey(int x, int y, int z) {
        static BlockPosKey of(net.minecraft.util.math.BlockPos pos) {
            return new BlockPosKey(pos.getX(), pos.getY(), pos.getZ());
        }
    }
}
