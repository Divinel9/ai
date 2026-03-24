package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

/**
 * Detect and classify obstacles in the companion's path.
 * Identifies walls, cliffs, water, lava, and cactus.
 */
public final class PathfindingObstacleDetector {
    private static final int SCAN_RADIUS = 3;
    private static final int CLIFF_DROP_THRESHOLD = 4;
    private static final long SCAN_COOLDOWN_TICKS = 10L;

    private long lastScanTick;
    private List<ObstacleInfo> lastResults = Collections.emptyList();

    public int tick(CompanionEntity companion) {
        try {
            if (companion == null || companion.getWorld() == null) return -1;
            long gameTime = companion.getWorld().getTime();
            if (gameTime - lastScanTick < SCAN_COOLDOWN_TICKS) return 0;
            lastScanTick = gameTime;
            lastResults = scan(companion);
            return lastResults.size();
        } catch (Exception e) {
            return -99;
        }
    }

    public List<ObstacleInfo> getLastResults() {
        return Collections.unmodifiableList(lastResults);
    }

    public boolean hasImpassableAhead(CompanionEntity companion) {
        try {
            if (companion == null || companion.getWorld() == null) return false;
            Direction facing = companion.getHorizontalFacing();
            BlockPos ahead = companion.getBlockPos().offset(facing);
            return classifyBlock(companion.getWorld(), ahead) == ObstacleType.WALL
                || classifyBlock(companion.getWorld(), ahead) == ObstacleType.LAVA;
        } catch (Exception e) {
            return false;
        }
    }

    public List<BlockPos> suggestAlternativeRoutes(CompanionEntity companion, BlockPos target) {
        try {
            if (companion == null || target == null) return Collections.emptyList();
            List<BlockPos> alternatives = new ArrayList<>();
            BlockPos pos = companion.getBlockPos();
            for (Direction dir : Direction.Type.HORIZONTAL) {
                BlockPos candidate = pos.offset(dir, 2);
                ObstacleType type = classifyBlock(companion.getWorld(), candidate);
                if (type == ObstacleType.NONE || type == ObstacleType.WATER) {
                    alternatives.add(candidate);
                }
            }
            return alternatives;
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }

    private List<ObstacleInfo> scan(CompanionEntity companion) {
        List<ObstacleInfo> results = new ArrayList<>();
        World world = companion.getWorld();
        BlockPos center = companion.getBlockPos();
        for (int dx = -SCAN_RADIUS; dx <= SCAN_RADIUS; dx++) {
            for (int dz = -SCAN_RADIUS; dz <= SCAN_RADIUS; dz++) {
                BlockPos checkPos = center.add(dx, 0, dz);
                ObstacleType type = classifyBlock(world, checkPos);
                if (type != ObstacleType.NONE) {
                    results.add(new ObstacleInfo(checkPos, type, type.passable));
                }
                if (isCliff(world, checkPos)) {
                    results.add(new ObstacleInfo(checkPos, ObstacleType.CLIFF, false));
                }
            }
        }
        return results;
    }

    private ObstacleType classifyBlock(World world, BlockPos pos) {
        BlockState state = world.getBlockState(pos);
        if (state.isOf(Blocks.LAVA)) return ObstacleType.LAVA;
        if (state.isOf(Blocks.WATER)) return ObstacleType.WATER;
        if (state.isOf(Blocks.CACTUS)) return ObstacleType.CACTUS;
        if (state.isSolidBlock(world, pos) && world.getBlockState(pos.up()).isSolidBlock(world, pos.up())) {
            return ObstacleType.WALL;
        }
        return ObstacleType.NONE;
    }

    private boolean isCliff(World world, BlockPos pos) {
        if (!world.getBlockState(pos).isAir()) return false;
        int drop = 0;
        BlockPos check = pos.down();
        while (drop < CLIFF_DROP_THRESHOLD + 1 && world.getBlockState(check).isAir()) {
            drop++;
            check = check.down();
        }
        return drop >= CLIFF_DROP_THRESHOLD;
    }

    public enum ObstacleType {
        NONE(true),
        WALL(false),
        CLIFF(false),
        WATER(true),
        LAVA(false),
        CACTUS(false);

        final boolean passable;
        ObstacleType(boolean passable) { this.passable = passable; }
    }

    public record ObstacleInfo(BlockPos pos, ObstacleType type, boolean passable) {}
}
