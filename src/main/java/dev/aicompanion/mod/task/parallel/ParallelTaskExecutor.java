package dev.aicompanion.mod.task.parallel;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

public final class ParallelTaskExecutor {
    public static final int MAX_PARALLEL = 2;
    public static final int MAX_PARALLEL_TASKS = MAX_PARALLEL;
    private static final int MAX_TEAM_SIZE = 4;
    private static final long SYNC_INTERVAL_TICKS = 20L;
    private static final long ROLE_ASSIGNMENT_TIMEOUT = 100L;
    private static final double PARALLEL_OVERHEAD_PENALTY = 0.1D;
    private static final int MAX_PARALLEL_FAILURES = 2;
    private final Deque<String> waiting = new ArrayDeque<>();
    private final List<String> runningTasks = new ArrayList<>();
    private final java.util.Map<String, TeamPlan> teamPlans = new java.util.LinkedHashMap<>();
    private int consecutiveFailures;

    public void submit(String taskId) {
        if (taskId == null || taskId.isBlank()) {
            return;
        }
        this.waiting.addLast(taskId);
        fillCapacity();
    }

    public void tick() {
        fillCapacity();
        if (!this.runningTasks.isEmpty()) {
            String current = this.runningTasks.remove(0);
            this.runningTasks.add(current);
        }
    }

    public void complete(String taskId) {
        this.runningTasks.remove(taskId);
        this.consecutiveFailures = 0;
        fillCapacity();
    }

    public void fail(String taskId) {
        this.runningTasks.remove(taskId);
        this.consecutiveFailures++;
        if (this.consecutiveFailures >= MAX_PARALLEL_FAILURES) {
            this.waiting.clear();
        }
        fillCapacity();
    }

    public boolean hasCapacity() {
        return this.runningTasks.size() < MAX_PARALLEL;
    }

    public List<String> getRunning() {
        return List.copyOf(this.runningTasks);
    }

    public int getWaitingCount() {
        return this.waiting.size();
    }

    public String emitBatchCode(int batchSize, int successCount, int failedCount) {
        return "task:parallel_complete:batch=" + Math.max(0, batchSize)
            + ":success=" + Math.max(0, successCount)
            + ":failed=" + Math.max(0, failedCount);
    }

    public double overheadPenalty() {
        return this.runningTasks.isEmpty() ? 0.0D : Math.min(1.0D, this.runningTasks.size() * PARALLEL_OVERHEAD_PENALTY);
    }

    public TeamPlan assignTeamTask(String taskId, List<String> members, long currentTick) {
        List<String> safeMembers = members == null ? List.of() : members.stream()
            .filter(member -> member != null && !member.isBlank())
            .distinct()
            .limit(MAX_TEAM_SIZE)
            .toList();
        java.util.Map<String, String> roles = new java.util.LinkedHashMap<>();
        for (int index = 0; index < safeMembers.size(); index++) {
            roles.put(safeMembers.get(index), switch (index) {
                case 0 -> "lead";
                case 1 -> "support";
                case 2 -> "haul";
                default -> "guard";
            });
        }
        TeamPlan plan = new TeamPlan(taskId == null ? "team_task" : taskId, roles, currentTick, currentTick);
        this.teamPlans.put(plan.taskId(), plan);
        return plan;
    }

    public boolean shouldSyncTeamTask(String taskId, long currentTick) {
        TeamPlan plan = taskId == null ? null : this.teamPlans.get(taskId);
        return plan != null && currentTick - plan.lastSyncTick() >= SYNC_INTERVAL_TICKS;
    }

    public TeamPlan touchTeamSync(String taskId, long currentTick) {
        TeamPlan plan = taskId == null ? null : this.teamPlans.get(taskId);
        if (plan == null) {
            return null;
        }
        TeamPlan updated = new TeamPlan(plan.taskId(), plan.roles(), plan.createdTick(), currentTick);
        this.teamPlans.put(taskId, updated);
        return updated;
    }

    public boolean isRoleAssignmentExpired(String taskId, long currentTick) {
        TeamPlan plan = taskId == null ? null : this.teamPlans.get(taskId);
        return plan != null && currentTick - plan.createdTick() > ROLE_ASSIGNMENT_TIMEOUT;
    }

    private void fillCapacity() {
        while (hasCapacity() && !this.waiting.isEmpty()) {
            this.runningTasks.add(this.waiting.removeFirst());
        }
    }

    public record TeamPlan(String taskId, java.util.Map<String, String> roles, long createdTick, long lastSyncTick) {
        public TeamPlan {
            taskId = taskId == null ? "team_task" : taskId;
            roles = java.util.Map.copyOf(roles == null ? java.util.Map.of() : roles);
            createdTick = Math.max(0L, createdTick);
            lastSyncTick = Math.max(createdTick, lastSyncTick);
        }
    }
}
