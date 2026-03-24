package dev.aicompanion.mod.task.resource;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.task.CompanionTask;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

public final class LocationRequirementValidator {
    public static final int LOCATION_REACHABLE_TIMEOUT = 200;
    private static final double MAX_REACH_DISTANCE = 96.0D;

    public boolean validateLocation(CompanionTask task, BlockPos currentPos, ServerWorld world) {
        if (task == null || currentPos == null) {
            return false;
        }
        BlockPos targetPos = readTargetPos(task.params());
        if (targetPos == null) {
            return true;
        }
        if (currentPos.getSquaredDistance(targetPos) > MAX_REACH_DISTANCE * MAX_REACH_DISTANCE) {
            return false;
        }
        return world == null || !world.getBlockState(targetPos).isAir() || targetPos.isWithinDistance(currentPos, MAX_REACH_DISTANCE);
    }

    private static BlockPos readTargetPos(JsonObject params) {
        if (params == null || !params.has("x") || !params.has("y") || !params.has("z")) {
            return null;
        }
        return new BlockPos(params.get("x").getAsInt(), params.get("y").getAsInt(), params.get("z").getAsInt());
    }
}
