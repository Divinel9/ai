package dev.aicompanion.mod.task.monitoring;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class TaskExecutionMonitor {
    public static final long TASK_TIMEOUT = 6000L;
    public static final int STUCK_THRESHOLD_TICKS = 200;
    private static final int LOG_MAX_SIZE = 100;
    private static final int LOG_ENTRY_MAX_LENGTH = 200;
    private static final long LOG_CLEANUP_INTERVAL = 6000L;
    private static final double TICK_BUDGET_MS = 5.0D;
    private static final double MEMORY_WARNING_MB = 50.0D;
    private static final int ERROR_HISTORY_SIZE = 200;
    private static final double SPIKE_THRESHOLD = 5.0D;
    private static final long STATS_REPORT_INTERVAL = 6000L;
    private final Map<String, Long> startTimes = new HashMap<>();
    private final Map<String, Integer> lastProgress = new HashMap<>();
    private final Map<String, Long> lastProgressTick = new HashMap<>();
    private final Map<String, Double> lastTickCostMs = new HashMap<>();
    private final Deque<CommandLogEntry> commandLogs = new ArrayDeque<>();
    private final Map<String, Deque<ErrorEntry>> errorsBySubsystem = new HashMap<>();

    public void startMonitoring(String taskId, long tick) {
        if (taskId == null || taskId.isBlank()) {
            return;
        }
        this.startTimes.put(taskId, Math.max(0L, tick));
    }

    public boolean checkTimeout(String taskId, long currentTick) {
        Long start = this.startTimes.get(taskId);
        return start != null && currentTick - start > TASK_TIMEOUT;
    }

    public long getElapsed(String taskId, long currentTick) {
        Long start = this.startTimes.get(taskId);
        return start == null ? 0L : Math.max(0L, currentTick - start);
    }

    public void recordProgress(String taskId, int progress, long currentTick) {
        if (taskId == null || taskId.isBlank()) {
            return;
        }
        int safeProgress = Math.max(0, progress);
        Integer previous = this.lastProgress.get(taskId);
        if (previous == null || safeProgress > previous) {
            this.lastProgressTick.put(taskId, Math.max(0L, currentTick));
        }
        this.lastProgress.put(taskId, safeProgress);
    }

    public boolean detectStuck(String taskId, long currentTick) {
        Long lastTick = this.lastProgressTick.get(taskId);
        return lastTick != null && currentTick - lastTick >= STUCK_THRESHOLD_TICKS;
    }

    public String emitStuckCode(String taskId, long noProgressTicks) {
        String safeTaskId = taskId == null || taskId.isBlank() ? "task" : taskId;
        return "task:stuck_detected:name=" + safeTaskId + ":no_progress_ticks=" + Math.max(0L, noProgressTicks);
    }

    public void recordTickCost(String taskId, double millis) {
        if (taskId == null || taskId.isBlank()) {
            return;
        }
        this.lastTickCostMs.put(taskId, Math.max(0.0D, millis));
    }

    public boolean isOverBudget(String taskId) {
        return this.lastTickCostMs.getOrDefault(taskId, 0.0D) > TICK_BUDGET_MS;
    }

    public boolean isMemoryWarning(double usedMb) {
        return usedMb >= MEMORY_WARNING_MB;
    }

    public void recordCommand(UUID playerId, String command, String result, long tick) {
        String safeCommand = sanitize(command);
        String safeResult = sanitize(result);
        if (safeCommand.isBlank() && safeResult.isBlank()) {
            return;
        }
        this.commandLogs.addFirst(new CommandLogEntry(playerId, safeCommand, safeResult, Math.max(0L, tick)));
        while (this.commandLogs.size() > LOG_MAX_SIZE) {
            this.commandLogs.removeLast();
        }
    }

    public List<CommandLogEntry> recentCommands(int limit) {
        int safeLimit = Math.max(0, Math.min(LOG_MAX_SIZE, limit));
        return this.commandLogs.stream().limit(safeLimit).toList();
    }

    public List<CommandLogEntry> recentCommandsForPlayer(UUID playerId, int limit) {
        if (playerId == null) {
            return List.of();
        }
        int safeLimit = Math.max(0, Math.min(LOG_MAX_SIZE, limit));
        return this.commandLogs.stream()
            .filter(entry -> playerId.equals(entry.playerId()))
            .limit(safeLimit)
            .toList();
    }

    public boolean shouldCleanupLogs(long tick) {
        return tick >= 0L && tick % LOG_CLEANUP_INTERVAL == 0L;
    }

    public void recordError(String subsystem, String errorType, long tick) {
        String safeSubsystem = subsystem == null || subsystem.isBlank() ? "task" : subsystem;
        String safeType = errorType == null || errorType.isBlank() ? "unknown" : errorType;
        Deque<ErrorEntry> history = this.errorsBySubsystem.computeIfAbsent(safeSubsystem, ignored -> new ArrayDeque<>());
        history.addFirst(new ErrorEntry(safeType, Math.max(0L, tick)));
        while (history.size() > ERROR_HISTORY_SIZE) {
            history.removeLast();
        }
    }

    public int errorCount(String subsystem) {
        return this.errorsBySubsystem.getOrDefault(subsystem == null ? "task" : subsystem, new ArrayDeque<>()).size();
    }

    public boolean isErrorSpike(String subsystem, long currentTick) {
        Deque<ErrorEntry> history = this.errorsBySubsystem.get(subsystem == null ? "task" : subsystem);
        if (history == null || history.isEmpty()) {
            return false;
        }
        long thresholdTick = Math.max(0L, currentTick) - 1200L;
        long recent = history.stream().filter(entry -> entry.tick() >= thresholdTick).count();
        return recent >= Math.round(SPIKE_THRESHOLD);
    }

    public boolean shouldReportStats(long tick) {
        return tick >= 0L && tick % STATS_REPORT_INTERVAL == 0L;
    }

    public String errorDashboard(long currentTick) {
        long safeTick = Math.max(0L, currentTick);
        return this.errorsBySubsystem.entrySet().stream()
            .sorted(Map.Entry.comparingByKey())
            .map(entry -> {
                long recent = entry.getValue().stream().filter(error -> safeTick - error.tick() <= 1200L).count();
                return entry.getKey() + "=" + recent;
            })
            .reduce((left, right) -> left + "," + right)
            .map(summary -> "task:error_dashboard:" + summary)
            .orElse("task:error_dashboard:empty");
    }

    private String sanitize(String value) {
        if (value == null || value.isBlank()) {
            return "";
        }
        String trimmed = value.trim().replaceAll("\\s+", " ");
        return trimmed.length() <= LOG_ENTRY_MAX_LENGTH ? trimmed : trimmed.substring(0, LOG_ENTRY_MAX_LENGTH);
    }

    public record CommandLogEntry(UUID playerId, String command, String result, long tick) {
        public CommandLogEntry {
            command = command == null ? "" : command;
            result = result == null ? "" : result;
            tick = Math.max(0L, tick);
        }
    }

    private record ErrorEntry(String type, long tick) {
        private ErrorEntry {
            type = type == null ? "unknown" : type;
            tick = Math.max(0L, tick);
        }
    }
}
