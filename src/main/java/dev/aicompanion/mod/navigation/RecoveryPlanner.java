package dev.aicompanion.mod.navigation;

import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/**
 * Diagnoses why a companion is stuck during navigation and produces a recovery plan.
 * Works on top of existing CompanionNavigation -- does not replace it.
 */
public final class RecoveryPlanner {

    /** Thresholds (ticks) for escalating recovery actions. */
    private static final int REPATH_THRESHOLD = 20;
    private static final int SIDESTEP_THRESHOLD = 35;
    private static final int VERTICAL_THRESHOLD = 50;
    private static final int BREAK_THRESHOLD = 65;
    private static final int BRIDGE_THRESHOLD = 80;
    private static final int RETREAT_THRESHOLD = 100;
    private static final int RELAXATION_THRESHOLD = 140;
    private static final int GIVEUP_THRESHOLD = 180;

    public enum RecoveryAction {
        REPATH,            // recalculate path
        LATERAL_SIDESTEP,  // step left/right to avoid obstacle
        VERTICAL_UNSTUCK,  // jump or descend
        BREAK_OBSTACLE,    // mine blocking block
        PLACE_BRIDGE,      // place block to cross gap
        RETREAT_AND_RETRY, // go back and try different route
        GOAL_RELAXATION,   // accept "near" instead of "exact"
        GIVE_UP            // fail with clear reason
    }

    public record RecoveryPlan(
        RecoveryAction action,
        String reason,
        BlockPos targetAdjustment
    ) {}

    /**
     * Diagnose why navigation is stuck and suggest a recovery plan.
     *
     * @param companion  the stuck companion entity
     * @param goal       the navigation goal
     * @param stuckTicks how many ticks the companion has been stationary
     * @param world      the server world
     * @return a recovery plan with action, reason, and optional adjusted target
     */
    public RecoveryPlan diagnose(
        CompanionEntity companion,
        GoalModel goal,
        int stuckTicks,
        ServerWorld world
    ) {
        BlockPos companionPos = companion.getBlockPos();
        BlockPos goalPos = goal.resolve(companion, world);

        // Phase 1: Simple repath (maybe path was invalidated)
        if (stuckTicks <= REPATH_THRESHOLD) {
            return new RecoveryPlan(RecoveryAction.REPATH, "path may be stale", goalPos);
        }

        // Phase 2: Lateral sidestep - check if blocked in front
        if (stuckTicks <= SIDESTEP_THRESHOLD) {
            BlockPos sideTarget = findSidestepTarget(companion, goalPos, world);
            if (sideTarget != null) {
                return new RecoveryPlan(RecoveryAction.LATERAL_SIDESTEP,
                    "blocked in front, sidestepping", sideTarget);
            }
            return new RecoveryPlan(RecoveryAction.REPATH, "sidestep failed, repath", goalPos);
        }

        // Phase 3: Vertical unstuck - try jumping
        if (stuckTicks <= VERTICAL_THRESHOLD) {
            boolean gapBelow = !world.getBlockState(companionPos.down()).blocksMovement();
            boolean blockAbove = world.getBlockState(companionPos.up(2)).blocksMovement();

            if (gapBelow) {
                // Falling into a hole - try to jump out
                return new RecoveryPlan(RecoveryAction.VERTICAL_UNSTUCK,
                    "in a gap, jumping up", companionPos.up());
            }
            if (!blockAbove) {
                return new RecoveryPlan(RecoveryAction.VERTICAL_UNSTUCK,
                    "blocked at feet level, jumping", companionPos.up());
            }
            return new RecoveryPlan(RecoveryAction.REPATH, "vertical unstuck failed", goalPos);
        }

        // Phase 4: Break obstacle
        if (stuckTicks <= BREAK_THRESHOLD) {
            BlockPos obstacle = findObstacle(companion, goalPos, world);
            if (obstacle != null) {
                BlockState state = world.getBlockState(obstacle);
                if (!state.isOf(Blocks.BEDROCK) && state.getHardness(world, obstacle) >= 0) {
                    return new RecoveryPlan(RecoveryAction.BREAK_OBSTACLE,
                        "breaking " + state.getBlock().getTranslationKey(), obstacle);
                }
            }
            return new RecoveryPlan(RecoveryAction.REPATH, "no breakable obstacle found", goalPos);
        }

        // Phase 5: Place bridge (gap detected)
        if (stuckTicks <= BRIDGE_THRESHOLD) {
            BlockPos gapPos = findGap(companion, goalPos, world);
            if (gapPos != null) {
                return new RecoveryPlan(RecoveryAction.PLACE_BRIDGE,
                    "gap detected, bridging", gapPos);
            }
            return new RecoveryPlan(RecoveryAction.REPATH, "no gap found", goalPos);
        }

        // Phase 6: Retreat and retry from a different angle
        if (stuckTicks <= RETREAT_THRESHOLD) {
            BlockPos retreatTarget = findRetreatTarget(companion, goalPos, world);
            return new RecoveryPlan(RecoveryAction.RETREAT_AND_RETRY,
                "retreating to try different route", retreatTarget);
        }

        // Phase 7: Goal relaxation (accept "close enough")
        if (stuckTicks <= RELAXATION_THRESHOLD) {
            return new RecoveryPlan(RecoveryAction.GOAL_RELAXATION,
                "relaxing goal precision", goalPos);
        }

        // Phase 8: Give up
        return new RecoveryPlan(RecoveryAction.GIVE_UP,
            "stuck for " + stuckTicks + " ticks, all recovery failed", goalPos);
    }

    /**
     * Find a position to the left or right of the current direction of travel.
     */
    private BlockPos findSidestepTarget(CompanionEntity companion, BlockPos goalPos, ServerWorld world) {
        Vec3d toGoal = Vec3d.ofCenter(goalPos).subtract(companion.getPos());
        if (toGoal.horizontalLengthSquared() < 0.01) return null;

        Vec3d normalized = toGoal.normalize();
        // Perpendicular directions (left and right)
        Vec3d left = new Vec3d(-normalized.z, 0, normalized.x);
        Vec3d right = new Vec3d(normalized.z, 0, -normalized.x);

        BlockPos leftPos = BlockPos.ofFloored(companion.getPos().add(left.multiply(2.0)));
        BlockPos rightPos = BlockPos.ofFloored(companion.getPos().add(right.multiply(2.0)));

        if (isStandable(world, leftPos)) return leftPos;
        if (isStandable(world, rightPos)) return rightPos;
        return null;
    }

    /**
     * Find a blocking block between the companion and the goal.
     */
    private BlockPos findObstacle(CompanionEntity companion, BlockPos goalPos, ServerWorld world) {
        Vec3d toGoal = Vec3d.ofCenter(goalPos).subtract(companion.getPos());
        if (toGoal.horizontalLengthSquared() < 0.01) return null;

        Vec3d dir = toGoal.normalize();
        BlockPos feetAhead = BlockPos.ofFloored(
            companion.getX() + dir.x * 0.9,
            companion.getY(),
            companion.getZ() + dir.z * 0.9
        );

        if (world.getBlockState(feetAhead).blocksMovement()) return feetAhead;
        BlockPos headAhead = feetAhead.up();
        if (world.getBlockState(headAhead).blocksMovement()) return headAhead;
        return null;
    }

    /**
     * Find a gap (air with no ground) between the companion and the goal.
     */
    private BlockPos findGap(CompanionEntity companion, BlockPos goalPos, ServerWorld world) {
        Vec3d toGoal = Vec3d.ofCenter(goalPos).subtract(companion.getPos());
        if (toGoal.horizontalLengthSquared() < 0.01) return null;

        Vec3d dir = toGoal.normalize();
        for (int i = 1; i <= 3; i++) {
            BlockPos check = BlockPos.ofFloored(
                companion.getX() + dir.x * i,
                companion.getY() - 1,
                companion.getZ() + dir.z * i
            );
            // Gap: no solid ground below feet level
            if (!world.getBlockState(check).blocksMovement()
                && !world.getBlockState(check.down()).blocksMovement()) {
                return check;
            }
        }
        return null;
    }

    /**
     * Find a retreat position (behind the companion, away from the goal).
     */
    private BlockPos findRetreatTarget(CompanionEntity companion, BlockPos goalPos, ServerWorld world) {
        Vec3d awayFromGoal = companion.getPos().subtract(Vec3d.ofCenter(goalPos));
        if (awayFromGoal.horizontalLengthSquared() < 0.01) {
            awayFromGoal = new Vec3d(1.0, 0, 0);
        }
        Vec3d retreatDir = awayFromGoal.normalize().multiply(5.0);
        BlockPos retreatPos = BlockPos.ofFloored(companion.getPos().add(retreatDir));

        // Search for a standable position near retreat target
        for (int dy = -2; dy <= 2; dy++) {
            BlockPos candidate = retreatPos.add(0, dy, 0);
            if (isStandable(world, candidate)) {
                return candidate;
            }
        }
        // Fallback: just go backwards a couple blocks
        BlockPos simpleRetreat = BlockPos.ofFloored(
            companion.getPos().add(awayFromGoal.normalize().multiply(3.0)));
        return simpleRetreat;
    }

    private boolean isStandable(ServerWorld world, BlockPos pos) {
        return !world.getBlockState(pos).blocksMovement()
            && !world.getBlockState(pos.up()).blocksMovement()
            && world.getBlockState(pos.down()).blocksMovement();
    }
}
