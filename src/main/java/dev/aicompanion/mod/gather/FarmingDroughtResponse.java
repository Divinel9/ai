package dev.aicompanion.mod.gather;

import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

final class FarmingDroughtResponse {
    static final int DROUGHT_WATER_THRESHOLD = 2;

    String respondToDrought(BlockPos fieldCenter, ServerWorld world) {
        if (fieldCenter == null || world == null) {
            return "farm:drought:field=unknown:action=observe";
        }
        return respondToDrought(fieldCenter, world.getDimension().ultrawarm() ? 0 : DROUGHT_WATER_THRESHOLD - 1);
    }

    String respondToDrought(BlockPos fieldCenter, int waterSourceCount) {
        String field = fieldCenter == null ? "0,0,0" : fieldCenter.getX() + "," + fieldCenter.getY() + "," + fieldCenter.getZ();
        String action = waterSourceCount < DROUGHT_WATER_THRESHOLD ? "deliver_water" : "monitor";
        return "farm:drought:field=" + field + ":action=" + action;
    }
}
