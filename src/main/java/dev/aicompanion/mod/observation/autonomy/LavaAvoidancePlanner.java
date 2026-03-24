package dev.aicompanion.mod.observation.autonomy;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

public final class LavaAvoidancePlanner {
    public static final int LAVA_DANGER_RADIUS = 3;
    public static final int LAVA_CRITICAL_DISTANCE = 3;
    public static final int LAVA_WARNING_DISTANCE = 5;
    public static final Set<String> DANGEROUS_BLOCKS = Set.of("lava", "fire", "magma_block", "cactus");

    public boolean shouldAvoid(String blockType) {
        return blockType != null && DANGEROUS_BLOCKS.contains(blockType.trim().toLowerCase(java.util.Locale.ROOT));
    }

    public Optional<String> planDetour(List<String> pathBlocks) {
        if (pathBlocks == null || pathBlocks.isEmpty()) {
            return Optional.empty();
        }
        return pathBlocks.stream()
            .map(block -> block == null ? "" : block.trim().toLowerCase(java.util.Locale.ROOT))
            .filter(this::shouldAvoid)
            .findFirst()
            .map(block -> "autonomy:detour:block=" + block + ":radius=" + LAVA_DANGER_RADIUS);
    }

    public Optional<LavaReport> detectNearbyLava(ServerWorld world, BlockPos center) {
        if (world == null || center == null) {
            return Optional.empty();
        }
        BlockPos nearest = null;
        int nearestDistance = Integer.MAX_VALUE;
        for (BlockPos pos : BlockPos.iterate(center.add(-LAVA_WARNING_DISTANCE, -2, -LAVA_WARNING_DISTANCE),
            center.add(LAVA_WARNING_DISTANCE, 2, LAVA_WARNING_DISTANCE))) {
            BlockState state = world.getBlockState(pos);
            if (!state.isOf(Blocks.LAVA)) {
                continue;
            }
            int distance = Math.max(0, (int) Math.floor(Math.sqrt(center.getSquaredDistance(pos))));
            if (distance <= LAVA_WARNING_DISTANCE && distance < nearestDistance) {
                nearestDistance = distance;
                nearest = pos.toImmutable();
            }
        }
        if (nearest == null) {
            return Optional.empty();
        }
        return Optional.of(new LavaReport(nearestDistance, nearest));
    }

    public String emitNearbyCode(int distance, BlockPos pos) {
        String severity = distance < LAVA_CRITICAL_DISTANCE ? "critical" : "warning";
        BlockPos safePos = pos == null ? BlockPos.ORIGIN : pos.toImmutable();
        return "observation:lava_nearby:severity=" + severity
            + ":distance=" + Math.max(0, distance)
            + ":pos=" + safePos.getX() + "," + safePos.getY() + "," + safePos.getZ();
    }

    public record LavaReport(int distance, BlockPos pos) {
    }
}
