package dev.aicompanion.mod.gather;

import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

final class FarmingNightPolicy {
    private static final int SAFE_LIGHT_LEVEL = 8;

    boolean canFarmAtNight(FarmingTaskController.FieldBounds field, ServerWorld world) {
        if (field == null || world == null || field.area() <= 0) {
            return false;
        }
        return hasEnoughLight(field, world) && hasPerimeterFence(field, world);
    }

    String emitCode(boolean canFarmAtNight) {
        return canFarmAtNight ? "farm:night_policy:safe" : "farm:night_policy:unsafe";
    }

    private boolean hasEnoughLight(FarmingTaskController.FieldBounds field, ServerWorld world) {
        for (BlockPos pos : BlockPos.iterate(field.min().up(), field.max().up())) {
            if (world.getLightLevel(pos) < SAFE_LIGHT_LEVEL) {
                return false;
            }
        }
        return true;
    }

    private boolean hasPerimeterFence(FarmingTaskController.FieldBounds field, ServerWorld world) {
        for (BlockPos pos : BlockPos.iterate(field.min().add(-1, 0, -1), field.max().add(1, 1, 1))) {
            if (pos.getX() != field.min().getX() - 1
                && pos.getX() != field.max().getX() + 1
                && pos.getZ() != field.min().getZ() - 1
                && pos.getZ() != field.max().getZ() + 1) {
                continue;
            }
            if (world.getBlockState(pos).isOf(Blocks.OAK_FENCE)
                || world.getBlockState(pos).getBlock().getTranslationKey().contains("fence")) {
                return true;
            }
        }
        return false;
    }
}
