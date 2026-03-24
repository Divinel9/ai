package dev.aicompanion.mod.util;
import net.minecraft.util.math.BlockPos;
public final class BlockPosUtils {
    private BlockPosUtils() {}
    public static double horizontalDistance(BlockPos a, BlockPos b) {
        double dx = a.getX() - b.getX();
        double dz = a.getZ() - b.getZ();
        return Math.sqrt(dx * dx + dz * dz);
    }
    public static boolean isWithinRadius(BlockPos center, BlockPos pos, double radius) {
        return center.getSquaredDistance(pos) <= radius * radius;
    }
    public static BlockPos midpoint(BlockPos a, BlockPos b) {
        return new BlockPos((a.getX() + b.getX()) / 2, (a.getY() + b.getY()) / 2, (a.getZ() + b.getZ()) / 2);
    }
}
