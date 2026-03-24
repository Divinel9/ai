package dev.aicompanion.mod.task.auto;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.memory.PointOfInterestMemory;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.util.math.BlockPos;

public final class AutoScoutAhead {
    public static final int SCOUT_DISTANCE = 32;
    private static final Set<String> HAZARD_KINDS = Set.of("hazard", "lava", "hostile");

    public ScoutReport scoutAhead(CompanionEntity companion, BlockPos destination, int scoutDistance) {
        if (companion == null || destination == null) {
            return ScoutReport.empty(destination);
        }
        BlockPos origin = companion.getBlockPos();
        int safeDistance = Math.max(1, scoutDistance);
        List<PointOfInterestMemory> hazards = HAZARD_KINDS.stream()
            .flatMap(kind -> companion.getMemorySystem().findPointsOfInterest(kind).stream())
            .filter(poi -> poi.position().isWithinDistance(origin, safeDistance))
            .filter(poi -> isAhead(origin, destination, poi.position(), safeDistance))
            .toList();
        Optional<BlockPos> nearestHazard = hazards.stream()
            .map(PointOfInterestMemory::position)
            .min((left, right) -> Double.compare(left.getSquaredDistance(origin), right.getSquaredDistance(origin)));
        return new ScoutReport(
            origin.getManhattanDistance(destination),
            hazards.size(),
            !hazards.isEmpty(),
            nearestHazard.orElse(null)
        );
    }

    private static boolean isAhead(BlockPos origin, BlockPos destination, BlockPos candidate, int scoutDistance) {
        double dirX = destination.getX() - origin.getX();
        double dirZ = destination.getZ() - origin.getZ();
        double lenSq = dirX * dirX + dirZ * dirZ;
        if (lenSq <= 0.0D) {
            return origin.isWithinDistance(candidate, scoutDistance);
        }
        double relX = candidate.getX() - origin.getX();
        double relZ = candidate.getZ() - origin.getZ();
        double projection = (relX * dirX + relZ * dirZ) / lenSq;
        return projection >= 0.0D
            && projection <= 1.0D
            && origin.isWithinDistance(candidate, scoutDistance);
    }

    public record ScoutReport(int pathLength, int hazardCount, boolean dangerAhead, BlockPos nearestHazard) {
        static ScoutReport empty(BlockPos destination) {
            return new ScoutReport(destination == null ? 0 : destination.getManhattanDistance(BlockPos.ORIGIN), 0, false, null);
        }

        public ScoutReport {
            pathLength = Math.max(0, pathLength);
            hazardCount = Math.max(0, hazardCount);
            nearestHazard = nearestHazard == null ? null : nearestHazard.toImmutable();
        }
    }
}
