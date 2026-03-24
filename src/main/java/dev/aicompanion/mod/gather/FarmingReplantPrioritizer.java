package dev.aicompanion.mod.gather;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import net.minecraft.util.math.BlockPos;

final class FarmingReplantPrioritizer {
    static final int REPLANT_PRIORITY_HIGH = 1;
    static final double WATER_PROXIMITY_BOOST = 0.3D;
    static final double CENTER_BOOST = 0.1D;
    static final double ROTATION_COMPLIANCE_BOOST = 0.2D;

    List<BlockPos> prioritizeReplanting(List<BlockPos> emptySlots, Map<String, Integer> seedInventory) {
        List<BlockPos> slots = emptySlots == null ? List.of() : emptySlots;
        int totalSeeds = seedInventory == null ? 0 : seedInventory.values().stream().mapToInt(value -> Math.max(0, value)).sum();
        return slots.stream()
            .sorted(Comparator.<BlockPos>comparingInt(pos -> priorityFor(pos, totalSeeds))
                .thenComparingInt(BlockPos::getY)
                .thenComparingInt(BlockPos::getX)
                .thenComparingInt(BlockPos::getZ))
            .toList();
    }

    private int priorityFor(BlockPos pos, int totalSeeds) {
        int base = totalSeeds > 0 ? REPLANT_PRIORITY_HIGH : REPLANT_PRIORITY_HIGH + 1;
        return base + Math.abs(pos.getX()) + Math.abs(pos.getZ());
    }

    double score(BlockPos pos, BlockPos center, boolean nearWater, boolean rotationFriendly) {
        if (pos == null) {
            return 0.0D;
        }
        double score = 1.0D;
        if (nearWater) {
            score += WATER_PROXIMITY_BOOST;
        }
        if (center != null && pos.isWithinDistance(center, 4.0D)) {
            score += CENTER_BOOST;
        }
        if (rotationFriendly) {
            score += ROTATION_COMPLIANCE_BOOST;
        }
        return score;
    }
}
