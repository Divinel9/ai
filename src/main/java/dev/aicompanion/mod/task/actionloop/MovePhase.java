package dev.aicompanion.mod.task.actionloop;

import dev.aicompanion.mod.ai.PathfindingEngine;
import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.BlockPos;

public final class MovePhase {
    private static final long MOVE_TIMEOUT_TICKS = 100L;
    private static final int MAX_FAILURES = 3;

    private final PathfindingEngine pathfindingEngine;

    public MovePhase(PathfindingEngine pathfindingEngine) {
        this.pathfindingEngine = pathfindingEngine;
    }

    public MoveOutcome execute(
        CompanionEntity companion,
        DecidePhase.ActionDecision decision,
        long phaseStartedTick,
        int failureCount
    ) {
        if (companion == null || decision == null) {
            return MoveOutcome.failed(failureCount + 1, "move:null");
        }
        if (!decision.requiresMovement(companion)) {
            companion.getNavigation().stop();
            return MoveOutcome.arrived(failureCount, "move:already_in_range");
        }
        Entity targetEntity = decision.targetEntity();
        if (targetEntity != null && targetEntity.isAlive()) {
            boolean started = companion.getNavigation().startMovingTo(targetEntity, moveSpeed(decision.actionType()));
            if (!started && failureCount + 1 >= MAX_FAILURES) {
                return MoveOutcome.failed(failureCount + 1, "move:entity_unreachable");
            }
            if (!started) {
                return MoveOutcome.running(failureCount + 1, "move:entity_retry");
            }
            return companion.squaredDistanceTo(targetEntity) <= 6.25D
                ? MoveOutcome.arrived(failureCount, "move:entity_arrived")
                : MoveOutcome.running(failureCount, "move:entity_running");
        }
        BlockPos targetPos = decision.targetPos();
        if (targetPos == null) {
            return MoveOutcome.arrived(failureCount, "move:no_target");
        }
        if (companion.squaredDistanceTo(targetPos.getX() + 0.5D, targetPos.getY(), targetPos.getZ() + 0.5D) <= 6.25D) {
            companion.getNavigation().stop();
            return MoveOutcome.arrived(failureCount, "move:block_arrived");
        }
        if (this.pathfindingEngine.executionState(companion).isEmpty()) {
            boolean started = this.pathfindingEngine.start(companion, targetPos, moveSpeed(decision.actionType()), "action-loop");
            if (!started && failureCount + 1 >= MAX_FAILURES) {
                return MoveOutcome.failed(failureCount + 1, "move:path_unreachable");
            }
        }
        PathfindingEngine.ExecutionStatus status = this.pathfindingEngine.tick(companion);
        if (status == PathfindingEngine.ExecutionStatus.COMPLETED) {
            return MoveOutcome.arrived(failureCount, "move:path_complete");
        }
        if (status == PathfindingEngine.ExecutionStatus.FAILED) {
            int nextFailures = failureCount + 1;
            if (nextFailures >= MAX_FAILURES || companion.getWorld().getTime() - phaseStartedTick >= MOVE_TIMEOUT_TICKS) {
                return MoveOutcome.failed(nextFailures, "move:path_failed");
            }
            return MoveOutcome.running(nextFailures, "move:path_retry");
        }
        if (companion.getWorld().getTime() - phaseStartedTick >= MOVE_TIMEOUT_TICKS) {
            int nextFailures = failureCount + 1;
            return nextFailures >= MAX_FAILURES
                ? MoveOutcome.failed(nextFailures, "move:timeout")
                : MoveOutcome.running(nextFailures, "move:timeout_retry");
        }
        return MoveOutcome.running(failureCount, "move:running");
    }

    private static double moveSpeed(DecidePhase.ActionType actionType) {
        return switch (actionType == null ? DecidePhase.ActionType.MOVE : actionType) {
            case ATTACK -> 1.15D;
            case EVADE -> 1.2D;
            default -> 1.0D;
        };
    }

    public record MoveOutcome(boolean arrived, boolean failed, int failureCount, String status) {
        public static MoveOutcome arrived(int failureCount, String status) {
            return new MoveOutcome(true, false, Math.max(0, failureCount), status == null ? "" : status);
        }

        public static MoveOutcome running(int failureCount, String status) {
            return new MoveOutcome(false, false, Math.max(0, failureCount), status == null ? "" : status);
        }

        public static MoveOutcome failed(int failureCount, String status) {
            return new MoveOutcome(false, true, Math.max(0, failureCount), status == null ? "" : status);
        }
    }
}
