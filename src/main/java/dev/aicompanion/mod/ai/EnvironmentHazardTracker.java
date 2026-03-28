package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.memory.MemoryEventType;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.BlockPos;
import dev.aicompanion.mod.AiCompanionMod;

/**
 * Track environmental hazards: lava pools, cliff edges, deep water, cactus patches.
 * Mark on memory map.
 */
public final class EnvironmentHazardTracker {
    private static final int SCAN_INTERVAL = 400;
    private static final int SCAN_RADIUS = 8;
    private static final int MAX_TRACKED = 32;

    private int cooldown;
    private final List<BlockPos> trackedHazards = new ArrayList<>();

    public void tick(CompanionEntity companion) {
        try {
            if (this.cooldown > 0) { this.cooldown--; return; }
            this.cooldown = SCAN_INTERVAL;

            if (companion.getWorld().isClient()) return;

            BlockPos center = companion.getBlockPos();
            int newHazards = 0;

            for (int dx = -SCAN_RADIUS; dx <= SCAN_RADIUS; dx++) {
                for (int dz = -SCAN_RADIUS; dz <= SCAN_RADIUS; dz++) {
                    for (int dy = -3; dy <= 3; dy++) {
                        BlockPos pos = center.add(dx, dy, dz);
                        BlockState state = companion.getWorld().getBlockState(pos);

                        String hazardType = classifyHazard(state, companion, pos);
                        if (hazardType != null && !this.trackedHazards.contains(pos)) {
                            if (this.trackedHazards.size() >= MAX_TRACKED) {
                                this.trackedHazards.remove(0);
                            }
                            this.trackedHazards.add(pos);
                            companion.getMemorySystem().rememberPointOfInterest(
                                "hazard", hazardType, pos, companion.getWorld().getTime());
                            newHazards++;
                        }
                    }
                }
            }

            if (newHazards > 0) {
                companion.getBehaviorSettings().setLastWorkCycleSummary(
                    "hazard:new_hazards_tracked:" + newHazards);
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("[EnvironmentHazardTracker] Swallowed exception", e); // Silently recover
        }
    }

    private String classifyHazard(BlockState state, CompanionEntity companion, BlockPos pos) {
        if (state.isOf(Blocks.LAVA)) return "lava_pool";
        if (state.isOf(Blocks.CACTUS)) return "cactus";
        if (state.isOf(Blocks.MAGMA_BLOCK)) return "magma";
        if (state.isAir() && companion.getWorld().getBlockState(pos.down()).isAir()
            && companion.getWorld().getBlockState(pos.down(2)).isAir()
            && companion.getWorld().getBlockState(pos.down(3)).isAir()) {
            return "cliff_edge";
        }
        return null;
    }

    public List<BlockPos> getTrackedHazards() {
        return List.copyOf(this.trackedHazards);
    }

    public int getTrackedCount() {
        return this.trackedHazards.size();
    }
}
