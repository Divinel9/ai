package dev.aicompanion.mod.observation;

import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.LightType;

import java.util.ArrayList;
import java.util.List;

/**
 * Counts dark spots and spawnable positions near the companion.
 * <p>
 * Interval: 60 ticks. Top-k: 5. Budget: 500 micros.
 * Scan radius: 16 blocks.
 */
final class LightObserverImpl implements EnvironmentObserver {

    private static final int SCAN_RADIUS = 16;
    private static final int SCAN_HEIGHT = 6;
    private static final int DARK_THRESHOLD = 7;
    private static final int SPAWN_DANGER_THRESHOLD = 0;

    @Override
    public String id() { return "light"; }

    @Override
    public int intervalTicks() { return 60; }

    @Override
    public int topK() { return 5; }

    @Override
    public int budgetMicros() { return 500; }

    @Override
    public List<ObservationResult> observe(CompanionEntity companion) {
        if (!(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return List.of();
        }

        BlockPos center = companion.getBlockPos();
        List<ObservationResult> results = new ArrayList<>();
        int darkSpotCount = 0;
        int spawnableCount = 0;
        BlockPos worstSpot = null;
        int worstLight = Integer.MAX_VALUE;

        // Sample every 2 blocks to keep within budget
        for (int dx = -SCAN_RADIUS; dx <= SCAN_RADIUS; dx += 2) {
            for (int dz = -SCAN_RADIUS; dz <= SCAN_RADIUS; dz += 2) {
                for (int dy = -SCAN_HEIGHT; dy <= SCAN_HEIGHT; dy += 2) {
                    BlockPos pos = center.add(dx, dy, dz);

                    // Only check air blocks that could be spawn-relevant
                    if (!serverWorld.getBlockState(pos).isAir()) continue;
                    if (!serverWorld.getBlockState(pos.down()).isSolidBlock(serverWorld, pos.down())) continue;

                    int blockLight = serverWorld.getLightLevel(LightType.BLOCK, pos);
                    int skyLight = serverWorld.getLightLevel(LightType.SKY, pos);
                    int combinedLight = Math.max(blockLight, skyLight);

                    if (combinedLight <= DARK_THRESHOLD) {
                        darkSpotCount++;
                        if (combinedLight < worstLight) {
                            worstLight = combinedLight;
                            worstSpot = pos.toImmutable();
                        }
                    }

                    if (blockLight <= SPAWN_DANGER_THRESHOLD && skyLight <= SPAWN_DANGER_THRESHOLD) {
                        spawnableCount++;
                    }
                }
            }
        }

        if (darkSpotCount > 0 && worstSpot != null) {
            // Priority scales with count of dark spots
            int priority = Math.min(80, darkSpotCount * 5);
            results.add(new ObservationResult(
                "dark_spot",
                darkSpotCount + " dark spots, worst at "
                    + worstSpot.getX() + "," + worstSpot.getY() + "," + worstSpot.getZ()
                    + " light=" + worstLight,
                priority,
                worstSpot
            ));
        }

        if (spawnableCount > 0) {
            int priority = Math.min(90, spawnableCount * 8);
            results.add(new ObservationResult(
                "spawnable_area",
                spawnableCount + " spawnable positions nearby",
                priority,
                worstSpot != null ? worstSpot : center
            ));
        }

        return results;
    }
}
