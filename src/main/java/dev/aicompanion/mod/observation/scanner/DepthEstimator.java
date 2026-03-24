package dev.aicompanion.mod.observation.scanner;

import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

public final class DepthEstimator {
    public static final int DEEPSLATE_LAYER_Y = 0;
    private static final int SURFACE_LAYER_Y = 80;
    private static final int SHALLOW_LAYER_Y = 56;
    private static final int MID_LAYER_Y = 24;

    public DepthInfo estimateDepth(ServerWorld world, BlockPos pos) {
        if (world == null || pos == null) {
            return estimateDepth(0, 0);
        }
        int surfaceY = world.getTopY(net.minecraft.world.Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ()) - 1;
        return estimateDepth(pos.getY(), Math.max(world.getSeaLevel(), surfaceY));
    }

    static DepthInfo estimateDepth(int y, int seaLevel) {
        String band;
        if (y <= DEEPSLATE_LAYER_Y) {
            band = "deepslate";
        } else if (y <= MID_LAYER_Y) {
            band = "deep";
        } else if (y <= SHALLOW_LAYER_Y) {
            band = "mid";
        } else if (y <= SURFACE_LAYER_Y) {
            band = "shallow";
        } else {
            band = "surface";
        }
        return new DepthInfo(y, band, y < seaLevel);
    }

    public record DepthInfo(int yLevel, String band, boolean belowSeaLevel) {
        public DepthInfo {
            band = band == null || band.isBlank() ? "surface" : band;
        }
    }
}
