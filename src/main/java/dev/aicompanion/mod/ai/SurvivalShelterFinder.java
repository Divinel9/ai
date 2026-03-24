package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public final class SurvivalShelterFinder {
    private static final int CAVE_SCAN_RADIUS = 16;
    private static final int SHELTER_SIZE = 3;
    private static final int TICK_INTERVAL = 40;
    private static final int MAX_SHELTERS_REMEMBERED = 10;
    private final List<BlockPos> knownShelters = new ArrayList<>();
    private int tickCounter;

    public String tick(CompanionEntity companion) {
        try {
            this.tickCounter++;
            if (this.tickCounter % TICK_INTERVAL != 0) {
                return "shelter:skip";
            }

            World world = companion.getWorld();
            BlockPos pos = companion.getBlockPos();
            boolean isNight = world.isNight();

            if (!isNight) {
                return "shelter:not_needed:daytime";
            }

            BlockPos nearest = findNearestKnownShelter(pos);
            if (nearest != null) {
                double dist = Math.sqrt(pos.getSquaredDistance(nearest));
                if (dist < 3.0D) {
                    return "shelter:at_shelter";
                }
                companion.getNavigation().startMovingTo(nearest.getX(), nearest.getY(), nearest.getZ(), 1.2D);
                return "shelter:navigating:dist=" + (int) dist;
            }

            BlockPos cave = findNearbyCave(world, pos);
            if (cave != null) {
                rememberShelter(cave);
                companion.getNavigation().startMovingTo(cave.getX(), cave.getY(), cave.getZ(), 1.2D);
                return "shelter:found_cave";
            }

            return "shelter:suggest_build:emergency_3x3";
        } catch (Exception e) {
            return "shelter:error";
        }
    }

    private BlockPos findNearbyCave(World world, BlockPos center) {
        for (int dx = -CAVE_SCAN_RADIUS; dx <= CAVE_SCAN_RADIUS; dx += 2) {
            for (int dz = -CAVE_SCAN_RADIUS; dz <= CAVE_SCAN_RADIUS; dz += 2) {
                for (int dy = -4; dy <= 0; dy++) {
                    BlockPos check = center.add(dx, dy, dz);
                    if (isShelterCandidate(world, check)) {
                        return check;
                    }
                }
            }
        }
        return null;
    }

    private boolean isShelterCandidate(World world, BlockPos pos) {
        if (!world.getBlockState(pos).isAir() || !world.getBlockState(pos.up()).isAir()) {
            return false;
        }
        int solidWalls = 0;
        BlockPos[] neighbors = {pos.north(), pos.south(), pos.east(), pos.west()};
        for (BlockPos n : neighbors) {
            if (!world.getBlockState(n).isAir()) {
                solidWalls++;
            }
        }
        return solidWalls >= 3 && !world.getBlockState(pos.up(2)).isAir();
    }

    private void rememberShelter(BlockPos pos) {
        if (this.knownShelters.size() >= MAX_SHELTERS_REMEMBERED) {
            this.knownShelters.remove(0);
        }
        this.knownShelters.add(pos);
    }

    private BlockPos findNearestKnownShelter(BlockPos current) {
        BlockPos nearest = null;
        double nearestDist = Double.MAX_VALUE;
        for (BlockPos shelter : this.knownShelters) {
            double dist = current.getSquaredDistance(shelter);
            if (dist < nearestDist) {
                nearestDist = dist;
                nearest = shelter;
            }
        }
        return nearest;
    }

    public List<BlockPos> getKnownShelters() {
        return List.copyOf(this.knownShelters);
    }
}
