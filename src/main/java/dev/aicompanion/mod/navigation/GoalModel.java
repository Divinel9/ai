package dev.aicompanion.mod.navigation;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.memory.PointOfInterestMemory;
import net.minecraft.entity.Entity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Sealed goal model for navigation targets.
 * Each variant represents a distinct navigation intent that can be resolved
 * to a concrete BlockPos and checked for achievement.
 */
public sealed interface GoalModel {

    /**
     * Navigate to an exact block position.
     */
    record GoalPos(BlockPos target) implements GoalModel {
        @Override
        public BlockPos resolve(CompanionEntity companion, ServerWorld world) {
            return target;
        }

        @Override
        public boolean isAchieved(CompanionEntity companion, ServerWorld world) {
            return horizontalDistSq(companion, target) <= 1.0
                && Math.abs(companion.getY() - target.getY()) <= 1.25;
        }

        @Override
        public String describe() {
            return "GoalPos(" + target.toShortString() + ")";
        }
    }

    /**
     * Navigate to within a radius of a block position.
     */
    record GoalNear(BlockPos target, double radius) implements GoalModel {
        @Override
        public BlockPos resolve(CompanionEntity companion, ServerWorld world) {
            return target;
        }

        @Override
        public boolean isAchieved(CompanionEntity companion, ServerWorld world) {
            return horizontalDistSq(companion, target) <= radius * radius
                && Math.abs(companion.getY() - target.getY()) <= Math.max(2.0, radius);
        }

        @Override
        public String describe() {
            return "GoalNear(" + target.toShortString() + ", r=" + radius + ")";
        }
    }

    /**
     * Navigate to a specific entity by UUID, maintaining follow distance.
     */
    record GoalEntity(UUID entityId, double followDist) implements GoalModel {
        @Override
        public BlockPos resolve(CompanionEntity companion, ServerWorld world) {
            Entity target = world.getEntity(entityId);
            return target != null ? target.getBlockPos() : companion.getBlockPos();
        }

        @Override
        public boolean isAchieved(CompanionEntity companion, ServerWorld world) {
            Entity target = world.getEntity(entityId);
            if (target == null) return true; // entity gone, consider achieved
            return companion.squaredDistanceTo(target) <= followDist * followDist;
        }

        @Override
        public String describe() {
            return "GoalEntity(uuid=" + entityId + ", dist=" + followDist + ")";
        }
    }

    /**
     * Navigate to a point of interest by kind/label.
     */
    record GoalPoi(String poiKind, String poiLabel) implements GoalModel {
        @Override
        public BlockPos resolve(CompanionEntity companion, ServerWorld world) {
            Optional<PointOfInterestMemory.PoiMatch> match =
                PointOfInterestMemory.findNearestPoi(companion.getBlockPos(), poiLabel.toLowerCase(java.util.Locale.ROOT));
            return match.map(PointOfInterestMemory.PoiMatch::position).orElse(companion.getBlockPos());
        }

        @Override
        public boolean isAchieved(CompanionEntity companion, ServerWorld world) {
            BlockPos resolved = resolve(companion, world);
            return horizontalDistSq(companion, resolved) <= 4.0
                && Math.abs(companion.getY() - resolved.getY()) <= 2.0;
        }

        @Override
        public String describe() {
            return "GoalPoi(kind=" + poiKind + ", label=" + poiLabel + ")";
        }
    }

    /**
     * Navigate inside a structure through its door.
     */
    record GoalInsideStructure(BlockPos doorPos, BlockPos interiorPos) implements GoalModel {
        @Override
        public BlockPos resolve(CompanionEntity companion, ServerWorld world) {
            // If close to door, go to interior; otherwise go to door first
            if (horizontalDistSq(companion, doorPos) <= 4.0) {
                return interiorPos;
            }
            return doorPos;
        }

        @Override
        public boolean isAchieved(CompanionEntity companion, ServerWorld world) {
            return horizontalDistSq(companion, interiorPos) <= 2.0
                && Math.abs(companion.getY() - interiorPos.getY()) <= 1.5;
        }

        @Override
        public String describe() {
            return "GoalInsideStructure(door=" + doorPos.toShortString() + ", interior=" + interiorPos.toShortString() + ")";
        }
    }

    /**
     * Follow a player, maintaining ideal distance.
     */
    record GoalFollow(UUID playerId, double idealDist) implements GoalModel {
        @Override
        public BlockPos resolve(CompanionEntity companion, ServerWorld world) {
            Entity player = world.getEntity(playerId);
            return player != null ? player.getBlockPos() : companion.getBlockPos();
        }

        @Override
        public boolean isAchieved(CompanionEntity companion, ServerWorld world) {
            Entity player = world.getEntity(playerId);
            if (player == null) return true;
            double distSq = companion.squaredDistanceTo(player);
            // Achieved when within ideal distance range (not too close, not too far)
            return distSq <= idealDist * idealDist && distSq >= (idealDist * 0.3) * (idealDist * 0.3);
        }

        @Override
        public String describe() {
            return "GoalFollow(player=" + playerId + ", idealDist=" + idealDist + ")";
        }
    }

    /**
     * Escape from a danger source, moving at least minDist away.
     */
    record GoalEscape(BlockPos dangerSource, double minDist) implements GoalModel {
        @Override
        public BlockPos resolve(CompanionEntity companion, ServerWorld world) {
            // Calculate escape direction: away from danger source
            Vec3d companionPos = companion.getPos();
            Vec3d dangerPos = Vec3d.ofCenter(dangerSource);
            Vec3d direction = companionPos.subtract(dangerPos);
            if (direction.lengthSquared() < 0.01) {
                // Right on top of danger, pick a random-ish direction
                direction = new Vec3d(1.0, 0.0, 0.0);
            }
            direction = direction.normalize().multiply(minDist + 2.0);
            BlockPos escapeTarget = BlockPos.ofFloored(companionPos.add(direction));
            return escapeTarget;
        }

        @Override
        public boolean isAchieved(CompanionEntity companion, ServerWorld world) {
            double distSq = companion.getBlockPos().getSquaredDistance(dangerSource);
            return distSq >= minDist * minDist;
        }

        @Override
        public String describe() {
            return "GoalEscape(danger=" + dangerSource.toShortString() + ", minDist=" + minDist + ")";
        }
    }

    /**
     * Patrol around an anchor point, visiting waypoints in order.
     */
    record GoalPatrol(BlockPos anchor, double radius, List<BlockPos> waypoints) implements GoalModel {
        @Override
        public BlockPos resolve(CompanionEntity companion, ServerWorld world) {
            if (waypoints == null || waypoints.isEmpty()) {
                return anchor;
            }
            // Find the nearest unvisited waypoint (simple: pick closest one farther than 2 blocks)
            BlockPos best = null;
            double bestDist = Double.MAX_VALUE;
            for (BlockPos wp : waypoints) {
                double dist = companion.getBlockPos().getSquaredDistance(wp);
                if (dist > 4.0 && dist < bestDist) {
                    bestDist = dist;
                    best = wp;
                }
            }
            return best != null ? best : waypoints.getFirst();
        }

        @Override
        public boolean isAchieved(CompanionEntity companion, ServerWorld world) {
            // Patrol is never truly "achieved" - it's continuous
            return false;
        }

        @Override
        public String describe() {
            return "GoalPatrol(anchor=" + anchor.toShortString() + ", r=" + radius + ", wp=" + (waypoints != null ? waypoints.size() : 0) + ")";
        }
    }

    // ─── Interface methods ───────────────────────────────────────────

    /**
     * Convert this goal to a concrete BlockPos target.
     * May require world lookup (e.g., for entity or POI goals).
     */
    BlockPos resolve(CompanionEntity companion, ServerWorld world);

    /**
     * Check if this goal has been achieved.
     */
    boolean isAchieved(CompanionEntity companion, ServerWorld world);

    /**
     * Describe this goal for logging.
     */
    String describe();

    // ─── Shared utility ──────────────────────────────────────────────

    private static double horizontalDistSq(CompanionEntity companion, BlockPos pos) {
        double dx = companion.getX() - (pos.getX() + 0.5);
        double dz = companion.getZ() - (pos.getZ() + 0.5);
        return dx * dx + dz * dz;
    }
}
