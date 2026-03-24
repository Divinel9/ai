package dev.aicompanion.mod.task;

import java.util.ArrayList;
import java.util.List;

public final class TaskConflictDetector {
    public List<TaskConflict> detect(List<CompanionTask> tasks) {
        List<CompanionTask> safeTasks = TaskSurfaceSupport.safeTasks(tasks);
        List<TaskConflict> conflicts = new ArrayList<>();
        for (int left = 0; left < safeTasks.size(); left++) {
            for (int right = left + 1; right < safeTasks.size(); right++) {
                CompanionTask a = safeTasks.get(left);
                CompanionTask b = safeTasks.get(right);
                String reason = conflictReason(a, b);
                if (!reason.isBlank()) {
                    conflicts.add(new TaskConflict(a.id(), b.id(), reason));
                }
            }
        }
        return List.copyOf(conflicts);
    }

    public String conflictReason(CompanionTask left, CompanionTask right) {
        if (left == null || right == null) {
            return "";
        }
        if (TaskSurfaceSupport.conflictKey(left).equals(TaskSurfaceSupport.conflictKey(right))) {
            return "duplicate_target";
        }
        if ("combat".equals(TaskSurfaceSupport.domain(left)) && "build".equals(TaskSurfaceSupport.domain(right))) {
            return "combat_vs_build";
        }
        if ("build".equals(TaskSurfaceSupport.domain(left)) && "combat".equals(TaskSurfaceSupport.domain(right))) {
            return "combat_vs_build";
        }
        return "";
    }

    public record TaskConflict(String leftTaskId, String rightTaskId, String reason) {
        public TaskConflict {
            leftTaskId = leftTaskId == null ? "" : leftTaskId;
            rightTaskId = rightTaskId == null ? "" : rightTaskId;
            reason = reason == null || reason.isBlank() ? "conflict" : reason;
        }

        public String statusCode() {
            return "task:conflict:left=" + this.leftTaskId + ":right=" + this.rightTaskId + ":reason=" + this.reason;
        }
    }
}
