package dev.aicompanion.mod.task;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.task.analysis.TaskExecutionAnalyzer;
import dev.aicompanion.mod.task.handler.TaskHandlerRegistry;
import dev.aicompanion.mod.task.monitoring.TaskExecutionMonitor;
import dev.aicompanion.mod.task.notification.TaskNotifier;
import dev.aicompanion.mod.task.preemption.TaskPreemptionManager;
import dev.aicompanion.mod.task.priority.PriorityRuleEngine;
import dev.aicompanion.mod.task.scheduler.TaskSchedulerV2;
import dev.aicompanion.mod.task.scheduler.TaskRepeatScheduler;
import dev.aicompanion.mod.task.visualization.TaskQueueSnapshot;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public final class TaskSystemManager {
    private static final int MAX_CONCURRENT_TASKS = 3;
    private static final int TASK_QUEUE_SIZE = 20;
    private static final int SYSTEM_TICK_INTERVAL = 5;
    private static final int OWNERSHIP_CHECK_INTERVAL = 100;
    private static final boolean INIT_ORDER_CHECK = true;
    private static final boolean NULL_HANDLER_FALLBACK = true;
    private static final boolean LAZY_INIT_ENABLED = true;
    private static final int MAX_PLAYERS_PER_COMPANION = 1;
    private static final int SHARED_MODE_MAX_PLAYERS = 4;
    private final TaskHandlerRegistry handlers = new TaskHandlerRegistry();
    private final TaskExecutionMonitor monitor = new TaskExecutionMonitor();
    private final TaskRepeatScheduler repeatScheduler = new TaskRepeatScheduler();
    private final PriorityRuleEngine priorityRules = new PriorityRuleEngine();
    private final TaskExecutionAnalyzer analyzer = new TaskExecutionAnalyzer();
    private final TaskNotifier notifier = new TaskNotifier();
    private final TaskPreemptionManager preemptionManager = new TaskPreemptionManager();
    private final TaskSchedulerV2 scheduler = new TaskSchedulerV2();
    private final Map<UUID, CompanionTaskQueue> playerQueues = new LinkedHashMap<>();
    private final Map<UUID, Long> ownerChangeTicks = new LinkedHashMap<>();
    private UUID activeOwner;

    public List<String> tick(CompanionEntity companion) {
        if (companion == null || companion.getWorld() == null || !isInitialized()) {
            return List.of();
        }
        long tick = companion.getWorld().getTime();
        List<String> signals = new ArrayList<>();
        if (tick % SYSTEM_TICK_INTERVAL != 0L) {
            return List.of();
        }
        syncOwnerQueue(companion, tick, signals);
        this.repeatScheduler.poll(tick).ifPresent(task -> {
            companion.getTaskQueue().enqueue(task);
            currentOwnerQueue(companion).enqueue(task);
            signals.add("task:repeat:name=" + task.actionId());
        });
        List<CompanionTask> queueSnapshot = safeQueueSnapshot(companion);
        TaskQueueSnapshot snapshot = TaskQueueSnapshot.snapshot(queueSnapshot);
        signals.add("task:queue_snapshot:size=" + snapshot.queueSize());
        if (snapshot.queueSize() > TASK_QUEUE_SIZE) {
            signals.add("task:queue_overflow:size=" + snapshot.queueSize());
        }
        companion.getTaskQueue().peek().ifPresent(task -> {
            this.monitor.startMonitoring(task.id(), tick);
            handlers.getHandler(task, tick).ifPresentOrElse(handler -> {
                maybePreempt(companion, task, signals);
                handler.execute(task, companion);
                if (task.status() == TaskStatus.FAILED && task.resultSummary().contains(":reason=")) {
                    this.handlers.recordFailure(handler, tick);
                    if (!this.handlers.isHandlerAvailable(handler, tick)) {
                        signals.add("task:handler_isolated:name=" + handler.getHandlerName().toLowerCase(Locale.ROOT));
                    }
                } else {
                    this.handlers.recordSuccess(handler);
                }
                monitor.recordProgress(task.id(), Math.max(1, task.executionTicks()), tick);
                if (monitor.detectStuck(task.id(), tick)) {
                    signals.add(monitor.emitStuckCode(task.id(), TaskExecutionMonitor.STUCK_THRESHOLD_TICKS));
                }
                TaskPriority resolvedPriority = priorityRules.resolve(
                    companion.getWorld().isNight(),
                    task.actionId().contains("COMBAT"),
                    task.actionId().contains("FARM")
                );
                if (notifier.shouldNotify(resolvedPriority == TaskPriority.CRITICAL, task.status() != TaskStatus.FAILED)) {
                    signals.add(notifier.emit(task.actionId(), task.status().name().toLowerCase(Locale.ROOT)));
                }
            }, () -> {
                if (NULL_HANDLER_FALLBACK) {
                    signals.add("task:handler_missing:name=" + task.actionId());
                }
            });
        });
        TaskSchedulerV2.Schedule schedule = this.scheduler.createSchedule(queueSnapshot, companion, tick);
        signals.add("task:schedule:entries=" + Math.min(MAX_CONCURRENT_TASKS, schedule.entries().size()));
        if (!this.handlers.isolatedHandlers(tick).isEmpty()) {
            signals.add("task:handler_isolation:count=" + this.handlers.isolatedHandlers(tick).size());
        }
        signals.add(analyzer.analyzeBottleneck(companion.getTaskQueue().getTaskHistory().stream()
            .map(task -> new TaskExecutionLog.LogEntry(task.actionId(), task.status().name().toLowerCase(java.util.Locale.ROOT), task.reason(), task.updatedAt()))
            .toList()));
        return List.copyOf(signals);
    }

    public CompanionTaskQueue queueForPlayer(UUID playerId) {
        if (playerId == null) {
            return new CompanionTaskQueue();
        }
        trimPlayerQueues();
        return this.playerQueues.computeIfAbsent(playerId, ignored -> new CompanionTaskQueue());
    }

    public void registerPlayerTask(UUID playerId, CompanionTask task) {
        if (playerId == null || task == null) {
            return;
        }
        queueForPlayer(playerId).enqueue(CompanionTask.fromNbt(task.toNbt()));
    }

    public Map<UUID, Integer> queueSizesByPlayer() {
        return this.playerQueues.entrySet().stream()
            .collect(java.util.stream.Collectors.toMap(
                Map.Entry::getKey,
                entry -> entry.getValue().size(),
                (left, right) -> left,
                LinkedHashMap::new
            ));
    }

    public void handleOwnerTransition(UUID previousOwner, UUID newOwner, long gameTime) {
        if (previousOwner != null) {
            this.ownerChangeTicks.put(previousOwner, gameTime);
            CompanionTaskQueue previousQueue = queueForPlayer(previousOwner);
            previousQueue.cancelAll(gameTime, "owner_transition");
            previousQueue.snapshot();
        }
        if (newOwner != null) {
            this.ownerChangeTicks.put(newOwner, gameTime);
            queueForPlayer(newOwner);
        }
        this.activeOwner = newOwner;
    }

    private void maybePreempt(CompanionEntity companion, CompanionTask current, List<String> signals) {
        if (companion == null || current == null || current.priority() == TaskPriority.CRITICAL) {
            return;
        }
        CompanionTask urgent = companion.getTaskQueue().snapshot().stream()
            .filter(task -> task != null && task.priority() == TaskPriority.CRITICAL)
            .findFirst()
            .orElse(null);
        if (urgent == null || urgent.id().equals(current.id())) {
            return;
        }
        if (this.preemptionManager.preempt(current, urgent)) {
            signals.add("task:preempt:name=" + current.actionId() + ":urgent=" + urgent.actionId());
        }
    }

    private void syncOwnerQueue(CompanionEntity companion, long tick, List<String> signals) {
        UUID owner = companion.getOwnerUuid();
        if (tick % OWNERSHIP_CHECK_INTERVAL == 0L) {
            trimPlayerQueues();
        }
        if (owner == null) {
            return;
        }
        if (this.activeOwner == null || !this.activeOwner.equals(owner)) {
            handleOwnerTransition(this.activeOwner, owner, tick);
            signals.add("task:owner_sync:owner=" + owner);
        }
        CompanionTaskQueue ownerQueue = queueForPlayer(owner);
        if (ownerQueue.snapshot().isEmpty() && !companion.getTaskQueue().snapshot().isEmpty()) {
            companion.getTaskQueue().snapshot().forEach(task -> ownerQueue.enqueue(CompanionTask.fromNbt(task.toNbt())));
        }
    }

    private CompanionTaskQueue currentOwnerQueue(CompanionEntity companion) {
        return companion == null || companion.getOwnerUuid() == null ? new CompanionTaskQueue() : queueForPlayer(companion.getOwnerUuid());
    }

    private void trimPlayerQueues() {
        int limit = Math.max(MAX_PLAYERS_PER_COMPANION, SHARED_MODE_MAX_PLAYERS);
        while (this.playerQueues.size() > limit) {
            UUID oldest = this.playerQueues.keySet().iterator().next();
            this.playerQueues.remove(oldest);
            this.ownerChangeTicks.remove(oldest);
        }
    }

    private boolean isInitialized() {
        return !INIT_ORDER_CHECK || (LAZY_INIT_ENABLED && this.handlers != null && this.scheduler != null && this.monitor != null);
    }

    private List<CompanionTask> safeQueueSnapshot(CompanionEntity companion) {
        if (companion == null || companion.getTaskQueue() == null) {
            return List.of();
        }
        List<CompanionTask> snapshot = companion.getTaskQueue().snapshot();
        return snapshot == null ? List.of() : snapshot;
    }
}
