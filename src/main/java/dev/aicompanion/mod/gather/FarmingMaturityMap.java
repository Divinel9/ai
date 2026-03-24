package dev.aicompanion.mod.gather;

import net.minecraft.block.BlockState;
import net.minecraft.block.CropBlock;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

final class FarmingMaturityMap {
    int getMatureCount(FarmingTaskController.FieldBounds field, ServerWorld world) {
        if (field == null || world == null || field.area() <= 0) {
            return 0;
        }
        int mature = 0;
        for (BlockPos farmlandPos : BlockPos.iterate(field.min(), field.max())) {
            BlockState cropState = world.getBlockState(farmlandPos.up());
            if (cropState.getBlock() instanceof CropBlock crop && crop.isMature(cropState)) {
                mature++;
            }
        }
        return mature;
    }

    int getTrackedCropCount(FarmingTaskController.FieldBounds field, ServerWorld world) {
        if (field == null || world == null || field.area() <= 0) {
            return 0;
        }
        int total = 0;
        for (BlockPos farmlandPos : BlockPos.iterate(field.min(), field.max())) {
            if (world.getBlockState(farmlandPos.up()).getBlock() instanceof CropBlock) {
                total++;
            }
        }
        return total;
    }

    String emitCode(FarmingTaskController.FieldBounds field, int matureCount, int totalCount) {
        String fieldId = field == null
            ? "0,0-0,0"
            : field.min().getX() + "," + field.min().getZ() + "-" + field.max().getX() + "," + field.max().getZ();
        return "farm:maturity:field=" + fieldId + ":mature=" + Math.max(0, matureCount) + ":total=" + Math.max(0, totalCount);
    }
}
