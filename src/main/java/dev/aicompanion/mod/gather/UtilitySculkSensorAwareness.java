package dev.aicompanion.mod.gather;

import java.util.List;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

final class UtilitySculkSensorAwareness {
    static final int SCULK_DETECTION_RANGE = 8;

    boolean detectSculkSensors(BlockPos center, int radius, ServerWorld world) {
        if (world == null) {
            return false;
        }
        BlockPos origin = center == null ? world.getSpawnPos() : center;
        int scan = Math.min(SCULK_DETECTION_RANGE, Math.max(0, radius));
        for (BlockPos pos : BlockPos.iterate(origin.add(-scan, -scan, -scan), origin.add(scan, scan, scan))) {
            if (world.getBlockState(pos).isOf(Blocks.SCULK_SENSOR)) {
                return true;
            }
        }
        return false;
    }

    String assessVibrationRisk(BlockPos pos) {
        BlockPos target = pos == null ? BlockPos.ORIGIN : pos;
        int risk = Math.abs(target.getX() + target.getZ()) % 3;
        String level = risk == 0 ? "low" : risk == 1 ? "medium" : "high";
        return "utility:sculk:risk=" + level + ":pos=" + target.getX() + "," + target.getY() + "," + target.getZ();
    }
}
