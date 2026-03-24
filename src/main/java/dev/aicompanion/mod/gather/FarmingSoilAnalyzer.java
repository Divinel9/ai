package dev.aicompanion.mod.gather;

import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;

final class FarmingSoilAnalyzer {
    static final double SOIL_SCAN_RADIUS = 32.0D;
    static final double FARMABLE_BLOCK_SCORE = 1.0D;
    static final double SAND_PENALTY = 0.3D;
    static final double STONE_PENALTY = 0.0D;

    int analyzeSoil(BlockPos pos, ServerWorld world) {
        if (pos == null || world == null) {
            return 0;
        }
        if (!world.getBlockState(pos).isOf(Blocks.FARMLAND)) {
            return 0;
        }
        int score = 40;
        if (world.getBlockState(pos).contains(Properties.MOISTURE)) {
            score += world.getBlockState(pos).get(Properties.MOISTURE) * 7;
        }
        if (pos.getY() >= 60 && pos.getY() <= 80) {
            score += 10;
        }
        String biome = world.getBiome(pos).getIdAsString();
        if (biome.contains("plains") || biome.contains("river")) {
            score += 10;
        }
        return Math.min(100, Math.max(0, score));
    }

    String emitCode(int score) {
        return "farm:soil:quality=" + Math.max(0, Math.min(100, score));
    }

    double scoreBlock(String blockId) {
        if (blockId == null || blockId.isBlank()) {
            return STONE_PENALTY;
        }
        String normalized = blockId.toLowerCase(java.util.Locale.ROOT);
        if (normalized.contains("farmland") || normalized.contains("dirt") || normalized.contains("grass")) {
            return FARMABLE_BLOCK_SCORE;
        }
        if (normalized.contains("sand")) {
            return SAND_PENALTY;
        }
        return STONE_PENALTY;
    }

    double farmableRatio(java.util.List<String> blockIds) {
        if (blockIds == null || blockIds.isEmpty()) {
            return 0.0D;
        }
        double total = 0.0D;
        for (String blockId : blockIds) {
            total += scoreBlock(blockId);
        }
        return Math.max(0.0D, Math.min(1.0D, total / blockIds.size()));
    }
}
