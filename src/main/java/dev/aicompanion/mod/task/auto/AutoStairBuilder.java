package dev.aicompanion.mod.task.auto;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

public final class AutoStairBuilder {
    public static final int STAIR_MAX_HEIGHT = 15;

    public Optional<StairPlan> planStairs(ServerWorld world, BlockPos cliffBase, int heightDiff) {
        if (cliffBase == null) {
            return Optional.empty();
        }
        int safeHeight = Math.max(1, heightDiff);
        if (safeHeight > STAIR_MAX_HEIGHT) {
            return Optional.empty();
        }
        List<BlockPos> steps = new ArrayList<>();
        for (int i = 0; i <= safeHeight; i++) {
            steps.add(cliffBase.add(i, i, 0).toImmutable());
        }
        return Optional.of(new StairPlan(List.copyOf(steps), safeHeight));
    }

    public record StairPlan(List<BlockPos> steps, int height) {
        public StairPlan {
            steps = steps == null ? List.of() : List.copyOf(steps);
            height = Math.max(0, height);
        }
    }
}
