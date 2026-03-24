package dev.aicompanion.mod.task.auto;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

public final class AutoGardenPlanner {
    public static final int GARDEN_MIN_SIZE = 3;

    public GardenPlan planGarden(ServerWorld world, BlockPos center, int size) {
        BlockPos safeCenter = center == null ? BlockPos.ORIGIN : center.toImmutable();
        int safeSize = Math.max(GARDEN_MIN_SIZE, size);
        List<Placement> placements = new ArrayList<>();
        int half = safeSize / 2;
        for (int x = -half; x <= half; x++) {
            for (int z = -half; z <= half; z++) {
                BlockPos pos = safeCenter.add(x, 0, z);
                String kind = (Math.abs(x) == half || Math.abs(z) == half) ? "flower" : "crop";
                placements.add(new Placement(pos, kind));
            }
        }
        return new GardenPlan(placements, safeSize);
    }

    public record GardenPlan(List<Placement> placements, int size) {
        public GardenPlan {
            placements = placements == null ? List.of() : List.copyOf(placements);
            size = Math.max(GARDEN_MIN_SIZE, size);
        }
    }

    public record Placement(BlockPos pos, String kind) {
        public Placement {
            pos = pos == null ? BlockPos.ORIGIN : pos.toImmutable();
            kind = kind == null || kind.isBlank() ? "flower" : kind;
        }
    }
}
