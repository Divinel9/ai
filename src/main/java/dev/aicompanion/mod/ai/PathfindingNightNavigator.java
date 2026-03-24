package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.memory.MemorySystem;
import dev.aicompanion.mod.memory.PointOfInterestMemory;
import java.util.Comparator;
import java.util.Optional;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.LightType;
import net.minecraft.world.World;

/**
 * Night-specific navigation.
 * Prefers lit paths, avoids dark areas with spawn potential, navigates to shelter.
 */
public final class PathfindingNightNavigator {
    private static final int DARK_THRESHOLD = 7;
    private static final int SPAWN_DANGER_LIGHT = 0;
    private static final int SCAN_RADIUS = 4;
    private static final long CHECK_INTERVAL_TICKS = 20L;
    private static final double SHELTER_SEARCH_RADIUS = 32.0D;
    private static final double NAVIGATION_SPEED = 1.0D;

    private long lastCheckTick;

    public int tick(CompanionEntity companion) {
        try {
            if (companion == null || companion.getWorld() == null) return 0;
            CompanionPerceptionSnapshot snapshot = companion.getPerceptionSnapshot();
            if (snapshot == null || !snapshot.isNight()) return 0;

            long gameTime = companion.getWorld().getTime();
            if (gameTime - lastCheckTick < CHECK_INTERVAL_TICKS) return 0;
            lastCheckTick = gameTime;

            BlockPos pos = companion.getBlockPos();
            if (isInDarkArea(companion.getWorld(), pos)) {
                Optional<BlockPos> litPos = findNearestLitPosition(companion.getWorld(), pos);
                if (litPos.isPresent()) {
                    companion.getNavigation().startMovingTo(
                        litPos.get().getX() + 0.5D, litPos.get().getY(), litPos.get().getZ() + 0.5D,
                        NAVIGATION_SPEED);
                    companion.getBehaviorSettings().setLastWorkCycleSummary("night_nav:seeking_light");
                    return 1;
                }
            }
            return 0;
        } catch (Exception e) {
            return -99;
        }
    }

    public boolean isInDarkArea(World world, BlockPos pos) {
        try {
            if (world == null || pos == null) return false;
            return world.getLightLevel(LightType.BLOCK, pos) < DARK_THRESHOLD
                && world.getLightLevel(LightType.SKY, pos) < DARK_THRESHOLD;
        } catch (Exception e) {
            return false;
        }
    }

    public boolean hasSpawnPotential(World world, BlockPos pos) {
        try {
            if (world == null || pos == null) return false;
            return world.getLightLevel(LightType.BLOCK, pos) <= SPAWN_DANGER_LIGHT
                && world.getBlockState(pos.down()).isSolidBlock(world, pos.down());
        } catch (Exception e) {
            return false;
        }
    }

    public Optional<BlockPos> findNearestLitPosition(World world, BlockPos center) {
        try {
            if (world == null || center == null) return Optional.empty();
            BlockPos best = null;
            int bestLight = DARK_THRESHOLD;
            for (int dx = -SCAN_RADIUS; dx <= SCAN_RADIUS; dx++) {
                for (int dz = -SCAN_RADIUS; dz <= SCAN_RADIUS; dz++) {
                    BlockPos check = center.add(dx, 0, dz);
                    int light = world.getLightLevel(LightType.BLOCK, check);
                    if (light > bestLight) {
                        bestLight = light;
                        best = check;
                    }
                }
            }
            return Optional.ofNullable(best);
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    public int navigateToShelter(CompanionEntity companion) {
        try {
            if (companion == null) return -1;
            MemorySystem memory = companion.getMemorySystem();
            if (memory == null) return -2;

            BlockPos companionPos = companion.getBlockPos();
            Optional<PointOfInterestMemory> shelter = memory.snapshotPointsOfInterest().stream()
                .filter(poi -> "shelter".equals(poi.kind()) || "home".equals(poi.kind()))
                .min(Comparator.comparingDouble(poi -> poi.position().getSquaredDistance(companionPos)));

            if (shelter.isPresent()) {
                BlockPos target = shelter.get().position();
                companion.getNavigation().startMovingTo(
                    target.getX() + 0.5D, target.getY(), target.getZ() + 0.5D, NAVIGATION_SPEED);
                companion.getBehaviorSettings().setLastWorkCycleSummary(
                    "night_nav:shelter:target=" + shelter.get().label());
                return 1;
            }
            return 0;
        } catch (Exception e) {
            return -99;
        }
    }
}
