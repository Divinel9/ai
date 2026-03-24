package dev.aicompanion.mod.task.handler;

import dev.aicompanion.mod.task.CompanionTask;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

public final class TaskHandlerRegistry {
    private static final boolean HANDLER_ISOLATION = true;
    private static final long HANDLER_RECOVERY_INTERVAL = 1200L;
    private static final int HANDLER_MAX_FAILURES = 5;
    private final List<TaskHandler> handlers = new ArrayList<>();
    private final Map<String, TaskHandler> byActionPrefix = new LinkedHashMap<>();
    private final Map<String, FailureState> handlerFailures = new LinkedHashMap<>();

    public TaskHandlerRegistry() {
        register(new MiningTaskHandler());
        register(new BuildTaskHandler());
        register(new CombatTaskHandler());
        register(new GatherTaskHandler());
        register(new FarmTaskHandler());
        register(new TradeTaskHandler());
        register(new ExploreTaskHandler());
        register(new CraftTaskHandler());
        register(new DefendTaskHandler());
        register(new TransportTaskHandler());
    }

    public void register(TaskHandler handler) {
        if (handler != null) {
            this.handlers.add(handler);
            this.byActionPrefix.put(handler.getHandlerName().replace("TaskHandler", "").toUpperCase(Locale.ROOT), handler);
        }
    }

    public Optional<TaskHandler> getHandler(CompanionTask task) {
        return getHandler(task, 0L);
    }

    public Optional<TaskHandler> getHandler(CompanionTask task, long currentTick) {
        if (task == null) {
            return Optional.empty();
        }
        String actionId = task.actionId().toUpperCase(Locale.ROOT);
        for (Map.Entry<String, TaskHandler> entry : this.byActionPrefix.entrySet()) {
            if (actionId.contains(entry.getKey()) && isHandlerAvailable(entry.getValue(), currentTick)) {
                return Optional.of(entry.getValue());
            }
        }
        return this.handlers.stream()
            .filter(handler -> isHandlerAvailable(handler, currentTick))
            .filter(handler -> handler.canHandle(task))
            .findFirst();
    }

    public Optional<TaskHandler> getHandler(String taskType) {
        return getHandler(taskType, 0L);
    }

    public Optional<TaskHandler> getHandler(String taskType, long currentTick) {
        if (taskType == null || taskType.isBlank()) {
            return Optional.empty();
        }
        String normalized = taskType.toUpperCase(Locale.ROOT);
        for (Map.Entry<String, TaskHandler> entry : this.byActionPrefix.entrySet()) {
            if (normalized.contains(entry.getKey()) && isHandlerAvailable(entry.getValue(), currentTick)) {
                return Optional.of(entry.getValue());
            }
        }
        return this.handlers.stream()
            .filter(handler -> isHandlerAvailable(handler, currentTick))
            .filter(handler -> handler.canHandle(taskType))
            .findFirst();
    }

    public void recordFailure(TaskHandler handler, long currentTick) {
        if (handler == null) {
            return;
        }
        String key = handlerKey(handler);
        FailureState state = this.handlerFailures.get(key);
        if (state == null) {
            this.handlerFailures.put(key, new FailureState(1, Math.max(0L, currentTick)));
            return;
        }
        this.handlerFailures.put(key, new FailureState(state.failures() + 1, Math.max(0L, currentTick)));
    }

    public void recordSuccess(TaskHandler handler) {
        if (handler == null) {
            return;
        }
        this.handlerFailures.remove(handlerKey(handler));
    }

    public boolean isHandlerAvailable(TaskHandler handler, long currentTick) {
        if (handler == null) {
            return false;
        }
        if (!HANDLER_ISOLATION) {
            return true;
        }
        FailureState state = this.handlerFailures.get(handlerKey(handler));
        return state == null
            || state.failures() < HANDLER_MAX_FAILURES
            || Math.max(0L, currentTick) - state.lastFailureTick() >= HANDLER_RECOVERY_INTERVAL;
    }

    public List<String> isolatedHandlers(long currentTick) {
        return this.handlers.stream()
            .filter(handler -> !isHandlerAvailable(handler, currentTick))
            .map(this::handlerKey)
            .toList();
    }

    private String handlerKey(TaskHandler handler) {
        return handler == null ? "" : handler.getHandlerName();
    }

    private record FailureState(int failures, long lastFailureTick) {
        private FailureState {
            failures = Math.max(0, failures);
            lastFailureTick = Math.max(0L, lastFailureTick);
        }
    }
}
