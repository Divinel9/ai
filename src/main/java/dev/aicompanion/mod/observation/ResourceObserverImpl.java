package dev.aicompanion.mod.observation;

import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.CropBlock;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Scans for ore blocks, mature crops, and containers near the companion.
 * <p>
 * Interval: 40 ticks. Top-k: 8. Budget: 800 micros.
 * Scan radius: 16 blocks.
 */
final class ResourceObserverImpl implements EnvironmentObserver {

    private static final int SCAN_RADIUS = 16;
    private static final int SCAN_HEIGHT = 8;

    /** Ore block priorities — higher = more valuable. */
    private static final Map<net.minecraft.block.Block, Integer> ORE_PRIORITIES = Map.ofEntries(
        Map.entry(Blocks.DIAMOND_ORE, 100),
        Map.entry(Blocks.DEEPSLATE_DIAMOND_ORE, 100),
        Map.entry(Blocks.EMERALD_ORE, 95),
        Map.entry(Blocks.DEEPSLATE_EMERALD_ORE, 95),
        Map.entry(Blocks.ANCIENT_DEBRIS, 90),
        Map.entry(Blocks.GOLD_ORE, 70),
        Map.entry(Blocks.DEEPSLATE_GOLD_ORE, 70),
        Map.entry(Blocks.NETHER_GOLD_ORE, 65),
        Map.entry(Blocks.LAPIS_ORE, 60),
        Map.entry(Blocks.DEEPSLATE_LAPIS_ORE, 60),
        Map.entry(Blocks.REDSTONE_ORE, 50),
        Map.entry(Blocks.DEEPSLATE_REDSTONE_ORE, 50),
        Map.entry(Blocks.IRON_ORE, 45),
        Map.entry(Blocks.DEEPSLATE_IRON_ORE, 45),
        Map.entry(Blocks.COPPER_ORE, 35),
        Map.entry(Blocks.DEEPSLATE_COPPER_ORE, 35),
        Map.entry(Blocks.COAL_ORE, 20),
        Map.entry(Blocks.DEEPSLATE_COAL_ORE, 20),
        Map.entry(Blocks.NETHER_QUARTZ_ORE, 30)
    );

    @Override
    public String id() { return "resource"; }

    @Override
    public int intervalTicks() { return 40; }

    @Override
    public int topK() { return 8; }

    @Override
    public int budgetMicros() { return 800; }

    @Override
    public List<ObservationResult> observe(CompanionEntity companion) {
        if (!(companion.getWorld() instanceof ServerWorld serverWorld)) {
            return List.of();
        }

        BlockPos center = companion.getBlockPos();
        List<ObservationResult> results = new ArrayList<>();

        for (int dx = -SCAN_RADIUS; dx <= SCAN_RADIUS; dx++) {
            for (int dz = -SCAN_RADIUS; dz <= SCAN_RADIUS; dz++) {
                for (int dy = -SCAN_HEIGHT; dy <= SCAN_HEIGHT; dy++) {
                    BlockPos pos = center.add(dx, dy, dz);
                    BlockState state = serverWorld.getBlockState(pos);

                    // Ores
                    Integer orePriority = ORE_PRIORITIES.get(state.getBlock());
                    if (orePriority != null) {
                        String name = state.getBlock().getTranslationKey();
                        results.add(new ObservationResult(
                            "ore",
                            name + " at " + pos.getX() + "," + pos.getY() + "," + pos.getZ(),
                            orePriority,
                            pos.toImmutable()
                        ));
                        continue;
                    }

                    // Mature crops
                    if (state.getBlock() instanceof CropBlock cropBlock) {
                        if (cropBlock.isMature(state)) {
                            results.add(new ObservationResult(
                                "crop",
                                "mature_crop at " + pos.getX() + "," + pos.getY() + "," + pos.getZ(),
                                40,
                                pos.toImmutable()
                            ));
                        }
                        continue;
                    }

                    // Containers (chests, barrels)
                    if (state.getBlock() instanceof ChestBlock
                        || state.getBlock() == Blocks.BARREL) {
                        results.add(new ObservationResult(
                            "container",
                            "container at " + pos.getX() + "," + pos.getY() + "," + pos.getZ(),
                            30,
                            pos.toImmutable()
                        ));
                    }
                }
            }
        }

        return results;
    }
}
