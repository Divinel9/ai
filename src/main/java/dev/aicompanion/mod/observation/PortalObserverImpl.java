package dev.aicompanion.mod.observation;

import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.List;

/**
 * Detects nether and end portals near the companion.
 * <p>
 * Interval: 100 ticks. Top-k: 2. Budget: 400 micros.
 * Scan radius: 20 blocks.
 */
final class PortalObserverImpl implements EnvironmentObserver {

    private static final int SCAN_RADIUS = 20;
    private static final int SCAN_HEIGHT = 10;

    @Override
    public String id() { return "portal"; }

    @Override
    public int intervalTicks() { return 100; }

    @Override
    public int topK() { return 2; }

    @Override
    public int budgetMicros() { return 400; }

    @Override
    public List<ObservationResult> observe(CompanionEntity companion) {
        if (!(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return List.of();
        }

        BlockPos center = companion.getBlockPos();
        List<ObservationResult> results = new ArrayList<>();

        boolean foundNether = false;
        boolean foundEnd = false;
        BlockPos netherPos = null;
        BlockPos endPos = null;

        // Sample every 2 blocks for efficiency
        for (int dx = -SCAN_RADIUS; dx <= SCAN_RADIUS; dx += 2) {
            for (int dz = -SCAN_RADIUS; dz <= SCAN_RADIUS; dz += 2) {
                for (int dy = -SCAN_HEIGHT; dy <= SCAN_HEIGHT; dy += 2) {
                    BlockPos pos = center.add(dx, dy, dz);
                    BlockState state = serverWorld.getBlockState(pos);

                    if (!foundNether && state.getBlock() == Blocks.NETHER_PORTAL) {
                        foundNether = true;
                        netherPos = pos.toImmutable();
                    }

                    if (!foundEnd && state.getBlock() == Blocks.END_PORTAL) {
                        foundEnd = true;
                        endPos = pos.toImmutable();
                    }

                    if (!foundEnd && state.getBlock() == Blocks.END_PORTAL_FRAME) {
                        // End portal frame (may not be active, but notable)
                        if (endPos == null) {
                            endPos = pos.toImmutable();
                        }
                    }

                    if (foundNether && foundEnd) break;
                }
                if (foundNether && foundEnd) break;
            }
            if (foundNether && foundEnd) break;
        }

        if (foundNether && netherPos != null) {
            results.add(new ObservationResult(
                "portal",
                "nether_portal at " + netherPos.getX() + "," + netherPos.getY() + "," + netherPos.getZ(),
                70,
                netherPos
            ));
        }

        if (foundEnd && endPos != null) {
            results.add(new ObservationResult(
                "portal",
                "end_portal at " + endPos.getX() + "," + endPos.getY() + "," + endPos.getZ(),
                90,
                endPos
            ));
        } else if (endPos != null) {
            // End portal frame only
            results.add(new ObservationResult(
                "portal",
                "end_portal_frame at " + endPos.getX() + "," + endPos.getY() + "," + endPos.getZ(),
                50,
                endPos
            ));
        }

        return results;
    }
}
