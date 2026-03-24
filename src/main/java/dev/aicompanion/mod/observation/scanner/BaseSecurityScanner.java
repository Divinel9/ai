package dev.aicompanion.mod.observation.scanner;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.LightType;

public final class BaseSecurityScanner {
    public static final int SECURITY_SCAN_RADIUS = 24;
    private static final int SECURITY_LIGHT_THRESHOLD = 7;

    public SecurityReport scanBase(BlockPos center, int radius, ServerWorld world) {
        if (center == null || world == null) {
            return SecurityReport.empty();
        }
        int safeRadius = Math.max(1, radius);
        List<BlockPos> darkSpots = new ArrayList<>();
        List<BlockPos> openEntrances = new ArrayList<>();
        List<BlockPos> spawnableSpots = new ArrayList<>();
        List<BlockPos> wallGaps = new ArrayList<>();
        for (int x = -safeRadius; x <= safeRadius; x++) {
            for (int y = -2; y <= 4; y++) {
                for (int z = -safeRadius; z <= safeRadius; z++) {
                    BlockPos pos = center.add(x, y, z);
                    BlockState state = world.getBlockState(pos);
                    if (world.getLightLevel(LightType.BLOCK, pos) < SECURITY_LIGHT_THRESHOLD && state.isAir()) {
                        darkSpots.add(pos.toImmutable());
                    }
                    if (isOpenEntrance(world, pos)) {
                        openEntrances.add(pos.toImmutable());
                    }
                    if (isSpawnable(world, pos)) {
                        spawnableSpots.add(pos.toImmutable());
                    }
                    if (isWallGap(world, pos)) {
                        wallGaps.add(pos.toImmutable());
                    }
                }
            }
        }
        return new SecurityReport(List.copyOf(darkSpots), List.copyOf(openEntrances), List.copyOf(spawnableSpots), List.copyOf(wallGaps));
    }

    static SecurityReport assessMetrics(int darkSpotCount, int entranceCount, int spawnableCount) {
        List<BlockPos> darkSpots = createPlaceholderPositions(darkSpotCount);
        List<BlockPos> openEntrances = createPlaceholderPositions(entranceCount);
        List<BlockPos> spawnableSpots = createPlaceholderPositions(spawnableCount);
        return new SecurityReport(darkSpots, openEntrances, spawnableSpots, List.of());
    }

    private static List<BlockPos> createPlaceholderPositions(int count) {
        List<BlockPos> positions = new ArrayList<>();
        for (int i = 0; i < Math.max(0, count); i++) {
            positions.add(new BlockPos(i, 64, 0));
        }
        return List.copyOf(positions);
    }

    private static boolean isOpenEntrance(ServerWorld world, BlockPos pos) {
        BlockState state = world.getBlockState(pos);
        if (!state.isAir()) {
            return false;
        }
        BlockState below = world.getBlockState(pos.down());
        return !below.isAir() && world.getBlockState(pos.up()).isAir() && world.getBlockState(pos.up(2)).isAir();
    }

    private static boolean isSpawnable(ServerWorld world, BlockPos pos) {
        if (!world.getBlockState(pos).isAir()) {
            return false;
        }
        if (world.getLightLevel(LightType.BLOCK, pos) >= SECURITY_LIGHT_THRESHOLD) {
            return false;
        }
        BlockState floor = world.getBlockState(pos.down());
        return !floor.isAir() && !floor.isOf(Blocks.WATER) && !floor.isOf(Blocks.LAVA);
    }

    private static boolean isWallGap(ServerWorld world, BlockPos pos) {
        if (!world.getBlockState(pos).isAir()) {
            return false;
        }
        return world.getBlockState(pos.down()).blocksMovement()
            && world.getBlockState(pos.up()).blocksMovement()
            && world.getBlockState(pos.north()).blocksMovement()
            && world.getBlockState(pos.south()).blocksMovement()
            && (world.getBlockState(pos.east()).isAir() || world.getBlockState(pos.west()).isAir());
    }

    public record SecurityReport(List<BlockPos> darkSpots, List<BlockPos> openEntrances, List<BlockPos> spawnableSpots, List<BlockPos> wallGaps) {
        public SecurityReport {
            darkSpots = darkSpots == null ? List.of() : List.copyOf(darkSpots);
            openEntrances = openEntrances == null ? List.of() : List.copyOf(openEntrances);
            spawnableSpots = spawnableSpots == null ? List.of() : List.copyOf(spawnableSpots);
            wallGaps = wallGaps == null ? List.of() : List.copyOf(wallGaps);
        }

        static SecurityReport empty() {
            return new SecurityReport(List.of(), List.of(), List.of(), List.of());
        }

        public String statusCode() {
            return "observation:base_security:dark=" + darkSpots.size()
                + ":entrances=" + openEntrances.size()
                + ":spawnable=" + spawnableSpots.size();
        }
    }
}
