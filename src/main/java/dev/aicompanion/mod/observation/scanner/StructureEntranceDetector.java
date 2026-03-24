package dev.aicompanion.mod.observation.scanner;

import java.util.Optional;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

public final class StructureEntranceDetector {
    private static final int ENTRANCE_SCAN_RADIUS = 32;

    public Optional<String> detect(BlockPos pos, String direction, boolean brightOutside, boolean darkInside) {
        if (pos == null || direction == null || direction.isBlank() || !brightOutside || !darkInside) {
            return Optional.empty();
        }
        BlockPos safePos = pos.toImmutable();
        return Optional.of("observation:entrance_found:pos="
            + safePos.getX() + "," + safePos.getY() + "," + safePos.getZ()
            + ":direction=" + direction);
    }

    public String detectEntrance(BlockPos pos, String structureType) {
        if (pos == null) {
            return "observation:entrance:structure=unknown:accessible=false";
        }
        String safeType = structureType == null || structureType.isBlank() ? "unknown" : structureType;
        return "observation:entrance:structure=" + safeType
            + ":pos=" + pos.getX() + "," + pos.getY() + "," + pos.getZ()
            + ":accessible=" + isAccessible(pos, false);
    }

    public String getEntranceDirection(BlockPos entrance, BlockPos interior) {
        if (entrance == null || interior == null) {
            return "unknown";
        }
        int dx = interior.getX() - entrance.getX();
        int dz = interior.getZ() - entrance.getZ();
        if (Math.abs(dx) >= Math.abs(dz)) {
            return dx >= 0 ? "east" : "west";
        }
        return dz >= 0 ? "south" : "north";
    }

    public boolean isAccessible(BlockPos entrance, boolean hasKey) {
        return entrance != null && (hasKey || entrance.getY() >= 0);
    }

    public List<BlockPos> detectEntrances(ServerWorld world, BlockPos center) {
        if (world == null || center == null) {
            return List.of();
        }
        List<BlockPos> entrances = new ArrayList<>();
        for (int dx = -ENTRANCE_SCAN_RADIUS; dx <= ENTRANCE_SCAN_RADIUS; dx++) {
            for (int dz = -ENTRANCE_SCAN_RADIUS; dz <= ENTRANCE_SCAN_RADIUS; dz++) {
                BlockPos pos = center.add(dx, 0, dz);
                if (!world.getBlockState(pos).isAir() || !world.getBlockState(pos.up()).isAir()) {
                    continue;
                }
                int walls = 0;
                for (net.minecraft.util.math.Direction direction : net.minecraft.util.math.Direction.Type.HORIZONTAL) {
                    if (world.getBlockState(pos.offset(direction)).blocksMovement()) {
                        walls++;
                    }
                }
                if (walls >= 2 && world.isSkyVisible(pos)) {
                    entrances.add(pos.toImmutable());
                }
            }
        }
        return List.copyOf(entrances);
    }
}
