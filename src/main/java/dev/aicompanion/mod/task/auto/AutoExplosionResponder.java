package dev.aicompanion.mod.task.auto;

import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.util.math.BlockPos;

public final class AutoExplosionResponder {
    public static final int EXPLOSION_SAFE_DISTANCE = 16;
    private static final float HIGH_POWER_THRESHOLD = 3.0f;

    public ExplosionResponse planResponse(BlockPos explosionPos, float power, CompanionEntity companion) {
        if (explosionPos == null || companion == null) {
            return new ExplosionResponse(ResponseAction.IGNORE, BlockPos.ORIGIN, 0);
        }
        BlockPos companionPos = companion.getBlockPos();
        int distance = companionPos.getManhattanDistance(explosionPos);
        if (distance <= EXPLOSION_SAFE_DISTANCE || power >= HIGH_POWER_THRESHOLD) {
            return new ExplosionResponse(ResponseAction.FLEE, stepAway(companionPos, explosionPos), distance);
        }
        return new ExplosionResponse(ResponseAction.INVESTIGATE, explosionPos, distance);
    }

    private static BlockPos stepAway(BlockPos companionPos, BlockPos dangerPos) {
        int deltaX = Integer.compare(companionPos.getX(), dangerPos.getX());
        int deltaZ = Integer.compare(companionPos.getZ(), dangerPos.getZ());
        return companionPos.add(deltaX * 4, 0, deltaZ * 4).toImmutable();
    }

    public enum ResponseAction {
        FLEE,
        INVESTIGATE,
        IGNORE
    }

    public record ExplosionResponse(ResponseAction action, BlockPos targetPos, int distance) {
        public ExplosionResponse {
            action = action == null ? ResponseAction.IGNORE : action;
            targetPos = targetPos == null ? BlockPos.ORIGIN : targetPos.toImmutable();
            distance = Math.max(0, distance);
        }
    }
}
