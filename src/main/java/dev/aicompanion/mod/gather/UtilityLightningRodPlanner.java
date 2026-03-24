package dev.aicompanion.mod.gather;

import net.minecraft.util.math.BlockPos;

final class UtilityLightningRodPlanner {
    static final int LIGHTNING_ROD_RANGE = 32;

    String planPlacement(BlockPos buildingCenter, int buildingRadius) {
        BlockPos center = buildingCenter == null ? BlockPos.ORIGIN : buildingCenter;
        int offset = Math.min(LIGHTNING_ROD_RANGE, Math.max(1, buildingRadius));
        BlockPos target = new BlockPos(center.getX() + offset, 66, center.getZ());
        return "utility:lightning_rod:pos=" + target.getX() + "," + target.getY() + "," + target.getZ() + ":range=" + LIGHTNING_ROD_RANGE;
    }
}
