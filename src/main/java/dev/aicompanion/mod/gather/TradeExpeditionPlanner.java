package dev.aicompanion.mod.gather;

import java.util.Comparator;
import java.util.List;
import net.minecraft.util.math.BlockPos;

final class TradeExpeditionPlanner {
    static final int EXPEDITION_MAX_DISTANCE = 256;

    record ExpeditionPlan(BlockPos destination, int budget, int distance) {}

    ExpeditionPlan planExpedition(BlockPos home, List<BlockPos> villageLocations, int budget) {
        BlockPos origin = home == null ? BlockPos.ORIGIN : home;
        List<BlockPos> safeLocations = villageLocations == null ? List.of() : villageLocations;
        BlockPos destination = safeLocations.stream()
            .filter(pos -> pos != null && horizontalDistance(origin, pos) <= EXPEDITION_MAX_DISTANCE)
            .min(Comparator.comparingInt(pos -> horizontalDistance(origin, pos)))
            .orElse(origin);
        return new ExpeditionPlan(destination, Math.max(0, budget), horizontalDistance(origin, destination));
    }

    private static int horizontalDistance(BlockPos a, BlockPos b) {
        return Math.abs(a.getX() - b.getX()) + Math.abs(a.getZ() - b.getZ());
    }

    String emitCode(ExpeditionPlan plan) {
        ExpeditionPlan safePlan = plan == null ? new ExpeditionPlan(BlockPos.ORIGIN, 0, 0) : plan;
        BlockPos dest = safePlan.destination();
        return "trade:expedition:dest="
            + dest.getX()
            + ","
            + dest.getY()
            + ","
            + dest.getZ()
            + ":budget="
            + safePlan.budget()
            + ":distance="
            + safePlan.distance();
    }
}
