package dev.aicompanion.mod.observation;

import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.List;

/**
 * Detects structures: villages (bell), nether fortresses (nether bricks), temples.
 * <p>
 * Interval: 60 ticks. Top-k: 3. Budget: 600 micros.
 * Scan radius: 24 blocks.
 */
final class StructureObserverImpl implements EnvironmentObserver {

    private static final int SCAN_RADIUS = 24;
    private static final int SCAN_HEIGHT = 12;

    @Override
    public String id() { return "structure"; }

    @Override
    public int intervalTicks() { return 60; }

    @Override
    public int topK() { return 3; }

    @Override
    public int budgetMicros() { return 600; }

    @Override
    public List<ObservationResult> observe(CompanionEntity companion) {
        if (!(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return List.of();
        }

        BlockPos center = companion.getBlockPos();
        List<ObservationResult> results = new ArrayList<>();

        boolean foundVillage = false;
        boolean foundFortress = false;
        boolean foundTemple = false;
        BlockPos villagePos = null;
        BlockPos fortressPos = null;
        BlockPos templePos = null;
        int netherBrickCount = 0;
        int sandstoneCount = 0;

        for (int dx = -SCAN_RADIUS; dx <= SCAN_RADIUS; dx += 2) {
            for (int dz = -SCAN_RADIUS; dz <= SCAN_RADIUS; dz += 2) {
                for (int dy = -SCAN_HEIGHT; dy <= SCAN_HEIGHT; dy += 2) {
                    BlockPos pos = center.add(dx, dy, dz);
                    BlockState state = serverWorld.getBlockState(pos);
                    net.minecraft.block.Block block = state.getBlock();

                    // Village: bell
                    if (block == Blocks.BELL && !foundVillage) {
                        foundVillage = true;
                        villagePos = pos.toImmutable();
                    }

                    // Nether fortress indicator: nether bricks concentration
                    if (block == Blocks.NETHER_BRICKS) {
                        netherBrickCount++;
                        if (fortressPos == null) {
                            fortressPos = pos.toImmutable();
                        }
                    }

                    // Temple indicator: chiseled stone bricks (stronghold/temple)
                    if (block == Blocks.CHISELED_STONE_BRICKS || block == Blocks.MOSSY_STONE_BRICKS) {
                        sandstoneCount++;
                        if (templePos == null) {
                            templePos = pos.toImmutable();
                        }
                    }

                    // Desert temple: TNT underground (diagnostic block)
                    if (block == Blocks.TNT && !foundTemple) {
                        foundTemple = true;
                        templePos = pos.toImmutable();
                    }
                }
            }
        }

        // Produce results
        if (foundVillage && villagePos != null) {
            results.add(new ObservationResult(
                "village",
                "village (bell) at " + villagePos.getX() + "," + villagePos.getY() + "," + villagePos.getZ(),
                80,
                villagePos
            ));
        }

        if (netherBrickCount >= 8 && fortressPos != null) {
            foundFortress = true;
            results.add(new ObservationResult(
                "fortress",
                "nether_fortress (nether_bricks=" + netherBrickCount + ") near "
                    + fortressPos.getX() + "," + fortressPos.getY() + "," + fortressPos.getZ(),
                85,
                fortressPos
            ));
        }

        if ((foundTemple || sandstoneCount >= 6) && templePos != null) {
            results.add(new ObservationResult(
                "temple",
                "temple/structure near " + templePos.getX() + "," + templePos.getY() + "," + templePos.getZ(),
                70,
                templePos
            ));
        }

        return results;
    }
}
