package dev.aicompanion.mod.observation.scanner;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.util.math.BlockPos;

public final class TraversabilityAnalyzer {
    private final Map<BlockPos, Double> traversability = new HashMap<>();

    public void put(BlockPos pos, String blockId) {
        if (pos == null) {
            return;
        }
        this.traversability.put(pos.toImmutable(), classify(blockId));
    }

    public double getTraversability(BlockPos pos) {
        return pos == null ? 1.0D : this.traversability.getOrDefault(pos.toImmutable(), 1.0D);
    }

    private double classify(String blockId) {
        if (blockId == null || blockId.isBlank()) {
            return 1.0D;
        }
        return switch (blockId) {
            case "lava", "void_air" -> 0.0D;
            case "water" -> 0.3D;
            case "fence", "wall" -> 0.2D;
            default -> 1.0D;
        };
    }
}
