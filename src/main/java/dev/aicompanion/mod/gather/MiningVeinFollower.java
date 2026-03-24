package dev.aicompanion.mod.gather;

import java.util.List;
import net.minecraft.util.math.BlockPos;

public final class MiningVeinFollower {
    public VeinPlan analyze(BlockPos focus, List<BlockPos> candidates) {
        if (focus == null || candidates == null || candidates.isEmpty()) {
            return new VeinPlan(0, 0, "gather:mining:vein:connected=0:steps=0:pass=false");
        }
        int connected = 0;
        int forwardSteps = 0;
        for (BlockPos candidate : candidates) {
            if (candidate == null) {
                continue;
            }
            int dx = Math.abs(candidate.getX() - focus.getX());
            int dy = Math.abs(candidate.getY() - focus.getY());
            int dz = Math.abs(candidate.getZ() - focus.getZ());
            if (dx <= 1 && dy <= 1 && dz <= 1) {
                connected++;
            }
            if (dx + dy + dz <= 3) {
                forwardSteps++;
            }
        }
        String statusCode = "gather:mining:vein:connected=" + connected + ":steps=" + forwardSteps + ":pass=" + (connected > 0);
        return new VeinPlan(connected, forwardSteps, statusCode);
    }

    public record VeinPlan(int connectedBlocks, int forwardSteps, String statusCode) {
        public VeinPlan {
            connectedBlocks = Math.max(0, connectedBlocks);
            forwardSteps = Math.max(0, forwardSteps);
            statusCode = statusCode == null || statusCode.isBlank()
                ? "gather:mining:vein:connected=0:steps=0:pass=false"
                : statusCode;
        }
    }
}
