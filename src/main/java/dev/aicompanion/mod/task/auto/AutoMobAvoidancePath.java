package dev.aicompanion.mod.task.auto;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.BlockPos;

public final class AutoMobAvoidancePath {
    public static final int AVOIDANCE_MIN_DISTANCE = 8;

    public List<BlockPos> calculateAvoidancePath(CompanionEntity companion, List<LivingEntity> hostiles, BlockPos destination) {
        if (destination == null) {
            return List.of();
        }
        BlockPos origin = companion == null ? BlockPos.ORIGIN : companion.getBlockPos();
        List<BlockPos> path = new ArrayList<>();
        path.add(origin.toImmutable());
        if (hostiles != null && !hostiles.isEmpty()) {
            hostiles.stream()
                .filter(entity -> entity != null)
                .min(Comparator.comparingDouble(entity -> entity.squaredDistanceTo(origin.getX(), origin.getY(), origin.getZ())))
                .ifPresent(closest -> path.add(new BlockPos(
                    origin.getX() + Integer.signum(origin.getX() - closest.getBlockX()) * AVOIDANCE_MIN_DISTANCE,
                    origin.getY(),
                    origin.getZ() + Integer.signum(origin.getZ() - closest.getBlockZ()) * AVOIDANCE_MIN_DISTANCE
                )));
        }
        path.add(destination.toImmutable());
        return List.copyOf(path);
    }
}
