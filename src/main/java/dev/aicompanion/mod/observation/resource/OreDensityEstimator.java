package dev.aicompanion.mod.observation.resource;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

public final class OreDensityEstimator {
    public static final int ORE_SCAN_RADIUS = 8;
    private static final String IRON_ORE = "iron_ore";
    private static final String COAL_ORE = "coal_ore";
    private static final String COPPER_ORE = "copper_ore";
    private static final String GOLD_ORE = "gold_ore";
    private static final String DIAMOND_ORE = "diamond_ore";

    public Map<String, Float> estimateDensity(ServerWorld world, BlockPos center, int radius) {
        if (world == null || center == null) {
            return estimateDensityFromCounts(Map.of(), 1);
        }
        int safeRadius = Math.max(1, radius);
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (int dx = -safeRadius; dx <= safeRadius; dx++) {
            for (int dy = -safeRadius; dy <= safeRadius; dy++) {
                for (int dz = -safeRadius; dz <= safeRadius; dz++) {
                    BlockState state = world.getBlockState(center.add(dx, dy, dz));
                    String oreId = oreId(state);
                    if (!oreId.isEmpty()) {
                        counts.merge(oreId, 1, Integer::sum);
                    }
                }
            }
        }
        int chunkEquivalent = Math.max(1, ((safeRadius * 2) + 1) * ((safeRadius * 2) + 1) / 256);
        return estimateDensityFromCounts(counts, chunkEquivalent);
    }

    static Map<String, Float> estimateDensityFromCounts(Map<String, Integer> counts, int chunkEquivalent) {
        Map<String, Float> density = new LinkedHashMap<>();
        int safeChunkEquivalent = Math.max(1, chunkEquivalent);
        if (counts == null || counts.isEmpty()) {
            density.put(IRON_ORE, 0.0F);
            density.put(COAL_ORE, 0.0F);
            density.put(COPPER_ORE, 0.0F);
            density.put(GOLD_ORE, 0.0F);
            density.put(DIAMOND_ORE, 0.0F);
            return density;
        }
        density.put(IRON_ORE, counts.getOrDefault(IRON_ORE, 0) / (float) safeChunkEquivalent);
        density.put(COAL_ORE, counts.getOrDefault(COAL_ORE, 0) / (float) safeChunkEquivalent);
        density.put(COPPER_ORE, counts.getOrDefault(COPPER_ORE, 0) / (float) safeChunkEquivalent);
        density.put(GOLD_ORE, counts.getOrDefault(GOLD_ORE, 0) / (float) safeChunkEquivalent);
        density.put(DIAMOND_ORE, counts.getOrDefault(DIAMOND_ORE, 0) / (float) safeChunkEquivalent);
        return density;
    }

    private static String oreId(BlockState state) {
        if (state == null) {
            return "";
        }
        if (state.isOf(Blocks.IRON_ORE) || state.isOf(Blocks.DEEPSLATE_IRON_ORE)) {
            return IRON_ORE;
        }
        if (state.isOf(Blocks.COAL_ORE) || state.isOf(Blocks.DEEPSLATE_COAL_ORE)) {
            return COAL_ORE;
        }
        if (state.isOf(Blocks.COPPER_ORE) || state.isOf(Blocks.DEEPSLATE_COPPER_ORE)) {
            return COPPER_ORE;
        }
        if (state.isOf(Blocks.GOLD_ORE) || state.isOf(Blocks.DEEPSLATE_GOLD_ORE) || state.isOf(Blocks.NETHER_GOLD_ORE)) {
            return GOLD_ORE;
        }
        if (state.isOf(Blocks.DIAMOND_ORE) || state.isOf(Blocks.DEEPSLATE_DIAMOND_ORE)) {
            return DIAMOND_ORE;
        }
        return "";
    }
}
