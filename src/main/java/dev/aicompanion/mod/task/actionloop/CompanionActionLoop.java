package dev.aicompanion.mod.task.actionloop;

import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.ai.PathfindingEngine;
import dev.aicompanion.mod.behavior.CompanionDirective;
import dev.aicompanion.mod.build.BuildController;
import dev.aicompanion.mod.build.DigController;
import dev.aicompanion.mod.dialogue.ResponseTemplateLoader;
import dev.aicompanion.mod.entity.CompanionEntity;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

public final class CompanionActionLoop {
    private static final long LOOP_TICK_BUDGET_NANOS = 5_000_000L;
    private static final int STUCK_TICKS = 60;
    private static final int DEBUG_LOG_INTERVAL = 100;

    private final ScanPhase scanPhase = new ScanPhase();
    private final DecidePhase decidePhase = new DecidePhase();
    private final MovePhase movePhase;
    private final ActPhase actPhase;
    private final Map<UUID, LoopState> states = new HashMap<>();

    public CompanionActionLoop(PathfindingEngine pathfindingEngine, DigController digController, BuildController buildController) {
        this.movePhase = new MovePhase(pathfindingEngine);
        this.actPhase = new ActPhase(digController, buildController);
    }

    public void tick(CompanionEntity companion) {
        if (companion == null || companion.getWorld() == null || !supportsDirective(companion.getBehaviorSettings().getCurrentDirective())) {
            clear(companion);
            return;
        }
        long startNanos = System.nanoTime();
        LoopState state = this.states.computeIfAbsent(companion.getUuid(), ignored -> LoopState.initial(companion.getWorld().getTime()));
        if (companion.getBehaviorSettings().hasRecentPlayerCommandHold(companion.getWorld().getTime()) && companion.getTaskQueue().isPaused()) {
            clear(companion);
            return;
        }
        state = trackStuck(companion, state);
        if (state.stuckTicks() >= STUCK_TICKS && state.failureCount() >= 2) {
            publish(companion, ResponseTemplateLoader.get("movement.stuck", "path:stuck"));
            clear(companion);
            return;
        }
        if (state.phase() == LoopPhase.SCAN) {
            state = state.withScan(this.scanPhase.execute(companion), companion.getWorld().getTime());
            if (budgetExceeded(startNanos)) {
                this.states.put(companion.getUuid(), state);
                return;
            }
        }
        if (state.phase() == LoopPhase.DECIDE) {
            DecidePhase.ActionDecision decision = this.decidePhase.execute(
                companion,
                state.scanResult(),
                companion.getCompanionBrain().getDigController(),
                companion.getCompanionBrain().getBuildController()
            );
            state = state.withDecision(decision, companion.getWorld().getTime(), decision.requiresMovement(companion));
            if (state.phase() == LoopPhase.SCAN) {
                this.states.put(companion.getUuid(), maybeDebug(companion, state));
                return;
            }
            if (budgetExceeded(startNanos)) {
                this.states.put(companion.getUuid(), state);
                return;
            }
        }
        if (state.phase() == LoopPhase.MOVE) {
            MovePhase.MoveOutcome outcome = this.movePhase.execute(companion, state.decision(), state.phaseStartedTick(), state.failureCount());
            if (outcome.failed()) {
                state = state.withFailureCount(outcome.failureCount()).withPhase(LoopPhase.SCAN, companion.getWorld().getTime()).withStatus(outcome.status());
            } else if (outcome.arrived()) {
                state = state.withFailureCount(outcome.failureCount()).withPhase(LoopPhase.ACT, companion.getWorld().getTime()).withStatus(outcome.status());
            } else {
                state = state.withFailureCount(outcome.failureCount()).withStatus(outcome.status());
                this.states.put(companion.getUuid(), maybeDebug(companion, state));
                return;
            }
            if (budgetExceeded(startNanos)) {
                this.states.put(companion.getUuid(), state);
                return;
            }
        }
        if (state.phase() == LoopPhase.ACT) {
            boolean acted = this.actPhase.execute(companion, state.decision());
            state = state.withStatus(acted ? "loop:act:done" : "loop:act:pending")
                .withPhase(LoopPhase.SCAN, companion.getWorld().getTime())
                .withFailureCount(acted ? 0 : state.failureCount());
        }
        this.states.put(companion.getUuid(), maybeDebug(companion, state));
    }

    public void interruptForPlayerCommand(CompanionEntity companion, String reason) {
        if (companion == null) {
            return;
        }
        clear(companion);
        companion.getBehaviorSettings().setLastWorkCycleSummary("loop:interrupt:reason=" + sanitize(reason));
    }

    public String runtimeStatusCode(CompanionEntity companion) {
        if (companion == null) {
            return "loop:idle";
        }
        LoopState state = this.states.get(companion.getUuid());
        if (state == null) {
            return "loop:idle";
        }
        DecidePhase.ActionDecision decision = state.decision();
        String action = decision == null ? "none" : decision.actionType().name().toLowerCase(Locale.ROOT);
        String target = decision == null || decision.targetPos() == null
            ? "none"
            : decision.targetPos().getX() + "," + decision.targetPos().getY() + "," + decision.targetPos().getZ();
        return "loop:phase=" + state.phase().name().toLowerCase(Locale.ROOT)
            + ":action=" + action
            + ":target=" + target
            + ":failures=" + state.failureCount()
            + ":stuck=" + state.stuckTicks();
    }

    private LoopState trackStuck(CompanionEntity companion, LoopState state) {
        String currentPos = companion.getBlockPos().getX() + "," + companion.getBlockPos().getY() + "," + companion.getBlockPos().getZ();
        int stuckTicks = currentPos.equals(state.lastPositionKey()) ? state.stuckTicks() + 1 : 0;
        return state.withPosition(currentPos, stuckTicks);
    }

    private LoopState maybeDebug(CompanionEntity companion, LoopState state) {
        if (companion != null && companion.getWorld() != null && companion.getWorld().getTime() % DEBUG_LOG_INTERVAL == 0L) {
            AiCompanionMod.LOGGER.debug("CompanionActionLoop phase={} status={} target={}", state.phase(), state.status(), state.decision() == null || state.decision().targetPos() == null ? "none" : state.decision().targetPos());
        }
        companion.getBehaviorSettings().setLastWorkCycleSummary(runtimeStatusCode(companion));
        return state;
    }

    private static boolean supportsDirective(CompanionDirective directive) {
        if (directive == null) {
            return false;
        }
        return switch (directive) {
            case COMBAT_SUPPORT, DIG_TERRAIN, BUILD_STRUCTURE, GATHER_RESOURCE, FARMING_ASSIST -> true;
            default -> false;
        };
    }

    private static boolean budgetExceeded(long startedAtNanos) {
        return System.nanoTime() - startedAtNanos >= LOOP_TICK_BUDGET_NANOS;
    }

    private void clear(CompanionEntity companion) {
        if (companion == null) {
            return;
        }
        this.states.remove(companion.getUuid());
    }

    private static String sanitize(String value) {
        if (value == null || value.isBlank()) {
            return "unknown";
        }
        String lower = value.toLowerCase(Locale.ROOT);
        StringBuilder builder = new StringBuilder();
        for (int index = 0; index < lower.length(); index++) {
            char character = lower.charAt(index);
            if ((character >= 'a' && character <= 'z') || (character >= '0' && character <= '9') || character == '_' || character == '-') {
                builder.append(character);
            } else {
                builder.append('_');
            }
        }
        return builder.toString();
    }

    private static void publish(CompanionEntity companion, String message) {
        if (companion == null || message == null || message.isBlank()) {
            return;
        }
        ServerPlayerEntity owner = companion.getOwnerPlayer();
        companion.getBehaviorSettings().setLastDialogueReply(message);
        if (owner != null && !dev.aicompanion.mod.util.StatusCodeBuilder.isStatusCode(message)) {
            owner.sendMessage(Text.literal("<" + companion.getDisplayName().getString() + "> " + message), false);
        }
    }

    private enum LoopPhase {
        SCAN,
        DECIDE,
        MOVE,
        ACT
    }

    private record LoopState(
        LoopPhase phase,
        ScanPhase.ScanResult scanResult,
        DecidePhase.ActionDecision decision,
        long phaseStartedTick,
        int failureCount,
        String lastPositionKey,
        int stuckTicks,
        String status
    ) {
        private static LoopState initial(long tick) {
            return new LoopState(LoopPhase.SCAN, ScanPhase.ScanResult.empty(), DecidePhase.ActionDecision.idle("loop:init"), tick, 0, "", 0, "loop:init");
        }

        private LoopState withScan(ScanPhase.ScanResult scanResult, long tick) {
            return new LoopState(LoopPhase.DECIDE, scanResult, this.decision, tick, this.failureCount, this.lastPositionKey, this.stuckTicks, "loop:scan");
        }

        private LoopState withDecision(DecidePhase.ActionDecision decision, long tick, boolean requiresMovement) {
            if (decision == null || decision.actionType() == DecidePhase.ActionType.IDLE) {
                return new LoopState(LoopPhase.SCAN, this.scanResult, decision, tick, this.failureCount, this.lastPositionKey, this.stuckTicks, "loop:idle");
            }
            return new LoopState(requiresMovement ? LoopPhase.MOVE : LoopPhase.ACT, this.scanResult, decision, tick, this.failureCount, this.lastPositionKey, this.stuckTicks, decision.reason());
        }

        private LoopState withPhase(LoopPhase phase, long tick) {
            return new LoopState(phase, this.scanResult, this.decision, tick, this.failureCount, this.lastPositionKey, this.stuckTicks, this.status);
        }

        private LoopState withFailureCount(int failureCount) {
            return new LoopState(this.phase, this.scanResult, this.decision, this.phaseStartedTick, Math.max(0, failureCount), this.lastPositionKey, this.stuckTicks, this.status);
        }

        private LoopState withPosition(String lastPositionKey, int stuckTicks) {
            return new LoopState(this.phase, this.scanResult, this.decision, this.phaseStartedTick, this.failureCount, lastPositionKey == null ? "" : lastPositionKey, Math.max(0, stuckTicks), this.status);
        }

        private LoopState withStatus(String status) {
            return new LoopState(this.phase, this.scanResult, this.decision, this.phaseStartedTick, this.failureCount, this.lastPositionKey, this.stuckTicks, status == null ? "" : status);
        }
    }
}
