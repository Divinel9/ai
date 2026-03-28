package dev.aicompanion.mod.task;

import dev.aicompanion.mod.action.ActionRegistry;
import dev.aicompanion.mod.behavior.RuntimeTaskResult;
import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.task.interrupt.TaskInterruptManager;
import dev.aicompanion.mod.task.preemption.TaskPreemptionManager;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Locale;
import java.util.Optional;
import dev.aicompanion.mod.AiCompanionMod;

public final class TaskController {
    private static final int MAX_RECENT_COMMANDS = 6;
    private static final long RESUME_DELAY_TICKS = 10L;

    private final TaskPreemptionManager preemptionManager = new TaskPreemptionManager();
    private final TaskInterruptManager interruptManager = new TaskInterruptManager();
    private final TaskSubsystemIntegrator taskSubIntegrator = new TaskSubsystemIntegrator();
    private final Deque<CommandRecord> recentCommands = new ArrayDeque<>();
    private CompanionTask pausedTask;
    private ActiveCommand activeCommand;
    private int interruptCount;
    private int completedCount;
    private int failedCount;
    private long totalResponseTicks;

    public void beginPlayerCommand(CompanionEntity companion, CompanionTask commandTask, long gameTime, String reason) {
        if (companion == null || commandTask == null) {
            return;
        }
        Optional<CompanionTask> current = companion.getTaskQueue().peek()
            .filter(task -> !task.isTerminal())
            .filter(task -> !isPlayerTask(task));
        current.ifPresent(task -> {
            this.pausedTask = CompanionTask.fromNbt(task.toNbt());
            this.interruptManager.interrupt(task.actionId(), 0, commandTask.actionId(), gameTime);
            this.preemptionManager.preempt(task.id(), commandTask.id());
            this.interruptCount++;
        });
        this.activeCommand = new ActiveCommand(commandTask.id(), commandTask.actionId(), sanitize(reason), gameTime, gameTime);
        companion.getBehaviorSettings().setLastWorkCycleSummary(
            "player_command:queued:action=" + commandTask.actionId().toLowerCase(Locale.ROOT)
                + ":reason=" + sanitize(reason)
        );
    }

    public void interruptCurrentTask(CompanionEntity companion, String reason) {
        if (companion == null) {
            return;
        }
        companion.getTaskQueue().peek()
            .filter(task -> !task.isTerminal())
            .filter(task -> !isPlayerTask(task))
            .ifPresent(task -> {
                this.pausedTask = CompanionTask.fromNbt(task.toNbt());
                this.interruptManager.interrupt(task.actionId(), 0, "player_command", companion.getWorld().getTime());
                this.interruptCount++;
            });
        companion.getBehaviorSettings().setLastWorkCycleSummary("player_command:interrupt:" + sanitize(reason));
    }

    public boolean pauseCurrentTask(CompanionEntity companion, String reason, long gameTime) {
        if (companion == null) {
            return false;
        }
        Optional<CompanionTask> head = companion.getTaskQueue().peek()
            .filter(task -> !task.isTerminal())
            .filter(task -> !isPlayerTask(task));
        if (head.isEmpty()) {
            companion.getTaskQueue().setPaused(true);
            companion.getBehaviorSettings().setLastWorkCycleSummary("player_command:pause:none");
            return false;
        }
        this.pausedTask = CompanionTask.fromNbt(head.get().toNbt());
        this.interruptManager.interrupt(head.get().actionId(), 0, "pause_task", gameTime);
        this.preemptionManager.preempt(head.get().id(), "pause_task");
        this.interruptCount++;
        companion.getTaskQueue().overrideForPlayerCommand(gameTime, "pause_task");
        companion.getTaskQueue().setPaused(true);
        companion.getBehaviorSettings().setLastWorkCycleSummary(
            "player_command:paused:action=" + head.get().actionId().toLowerCase(Locale.ROOT)
                + ":reason=" + sanitize(reason)
        );
        return true;
    }

    public boolean resumePausedTask(CompanionEntity companion, ActionRegistry actionRegistry, long gameTime) {
        if (companion == null || this.pausedTask == null) {
            if (companion != null) {
                companion.getTaskQueue().overrideForPlayerCommand(gameTime, "resume_none");
                companion.getTaskQueue().setPaused(false);
                companion.getBehaviorSettings().setLastWorkCycleSummary("player_command:resume:none");
            }
            return false;
        }
        CompanionTaskQueue queue = companion.getTaskQueue();
        CompanionTask resumeTask = CompanionTask.fromNbt(this.pausedTask.toNbt());
        resumeTask.markPending(Math.max(gameTime, resumeTask.updatedAt() + RESUME_DELAY_TICKS));
        queue.replaceWith(java.util.List.of(resumeTask), gameTime, "player-command-resume");
        queue.setPaused(false);
        queue.markHeadActive(gameTime);
        if (actionRegistry != null) {
            actionRegistry.syncFromQueue(companion);
        }
        companion.getBehaviorSettings().setLastWorkCycleSummary(
            "player_command:resume:action=" + resumeTask.actionId().toLowerCase(Locale.ROOT)
        );
        this.pausedTask = null;
        this.interruptManager.resume();
        this.preemptionManager.resume();
        return true;
    }

    public boolean hasPausedTask() {
        return this.pausedTask != null;
    }

    public void tick(CompanionEntity companion, ActionRegistry actionRegistry) {
        if (companion == null || companion.getWorld() == null) {
            return;
        }
        long currentTick = companion.getWorld().getTime();
        try {
            this.taskSubIntegrator.tick(companion, currentTick);
        } catch (Exception ignored) {
            AiCompanionMod.LOGGER.debug("[TaskController] Swallowed exception", ignored);
        }
        if (this.activeCommand == null) {
            return;
        }
        Optional<RuntimeTaskResult> latestResult = companion.getBehaviorSettings().getLatestVerifiedRuntimeResult()
            .filter(result -> result.matches(this.activeCommand.taskId(), this.activeCommand.actionId()))
            .filter(result -> result.recordedAtTick() < 0L || result.recordedAtTick() >= this.activeCommand.startedAtTick());
        if (latestResult.isPresent()) {
            RuntimeTaskResult result = latestResult.get();
            finishActiveCommand(companion, actionRegistry, result.success(), result.detail(), companion.getWorld().getTime());
            return;
        }
        Optional<CompanionTask> head = companion.getTaskQueue().peek();
        if (head.isPresent() && !head.get().id().equals(this.activeCommand.taskId()) && !isPlayerTask(head.get())) {
            finishActiveCommand(companion, actionRegistry, true, "player_command:preempted_by_followup", companion.getWorld().getTime());
        }
    }

    public void finishActiveCommand(CompanionEntity companion, ActionRegistry actionRegistry, boolean success, String detail, long gameTime) {
        if (companion == null || this.activeCommand == null) {
            return;
        }
        ActiveCommand command = this.activeCommand;
        this.activeCommand = null;
        long elapsed = Math.max(0L, gameTime - command.startedAtTick());
        this.totalResponseTicks += elapsed;
        if (success) {
            this.completedCount++;
        } else {
            this.failedCount++;
        }
        remember(new CommandRecord(command.actionId(), sanitize(command.reason()), success, elapsed, gameTime));
        companion.getBehaviorSettings().setLastWorkCycleSummary(
            "player_command:" + (success ? "completed" : "failed")
                + ":action=" + command.actionId().toLowerCase(Locale.ROOT)
                + ":elapsed=" + elapsed
        );
        if (success) {
            tryResumePausedTask(companion, actionRegistry, gameTime);
        } else {
            this.pausedTask = null;
        }
    }

    public void clearActiveCommand(String reason) {
        this.activeCommand = null;
        this.pausedTask = null;
    }

    public String runtimeStatusCode() {
        if (this.activeCommand == null) {
            return "player_command:idle";
        }
        return "player_command:active:action=" + this.activeCommand.actionId().toLowerCase(Locale.ROOT)
            + ":reason=" + sanitize(this.activeCommand.reason());
    }

    public String statsCode() {
        return statsCodeForTest(this.interruptCount, this.completedCount, this.failedCount, this.totalResponseTicks);
    }

    public java.util.List<String> recentCommandCodes() {
        return this.recentCommands.stream()
            .map(record -> "player_command:history:action=" + record.actionId()
                + ":success=" + record.success()
                + ":elapsed=" + record.elapsedTicks())
            .toList();
    }

    private void tryResumePausedTask(CompanionEntity companion, ActionRegistry actionRegistry, long gameTime) {
        if (!shouldResumePausedTaskForTest(true, companion.getTaskQueue().peek().isEmpty(), this.pausedTask != null)) {
            return;
        }
        resumePausedTask(companion, actionRegistry, gameTime);
    }

    private boolean isPlayerTask(CompanionTask task) {
        if (task == null || task.source() == null) {
            return false;
        }
        String source = task.source().toLowerCase(Locale.ROOT);
        return source.contains("player") || source.contains("voice") || source.contains("chat");
    }

    static boolean shouldResumePausedTaskForTest(boolean commandSuccess, boolean queueEmpty, boolean hasPausedTask) {
        return commandSuccess && queueEmpty && hasPausedTask;
    }

    static String statsCodeForTest(int interrupts, int completed, int failed, long totalResponseTicks) {
        long average = completed + failed == 0 ? 0L : Math.round(totalResponseTicks / (double) Math.max(1, completed + failed));
        return "player_command:stats:interrupts=" + Math.max(0, interrupts)
            + ":completed=" + Math.max(0, completed)
            + ":failed=" + Math.max(0, failed)
            + ":avg_response=" + Math.max(0L, average);
    }

    private void remember(CommandRecord record) {
        this.recentCommands.addFirst(record);
        while (this.recentCommands.size() > MAX_RECENT_COMMANDS) {
            this.recentCommands.removeLast();
        }
    }

    private String sanitize(String raw) {
        if (raw == null || raw.isBlank()) {
            return "unknown";
        }
        String normalized = raw.toLowerCase(Locale.ROOT);
        StringBuilder builder = new StringBuilder();
        for (int index = 0; index < normalized.length(); index++) {
            char character = normalized.charAt(index);
            if ((character >= 'a' && character <= 'z') || (character >= '0' && character <= '9') || character == '_' || character == '-') {
                builder.append(character);
            } else {
                builder.append('_');
            }
        }
        return builder.toString();
    }

    private record ActiveCommand(String taskId, String actionId, String reason, long startedAtTick, long queuedAtTick) {
    }

    private record CommandRecord(String actionId, String reason, boolean success, long elapsedTicks, long finishedAtTick) {
    }
}
