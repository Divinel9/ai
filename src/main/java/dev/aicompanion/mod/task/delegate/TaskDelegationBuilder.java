package dev.aicompanion.mod.task.delegate;

import dev.aicompanion.mod.task.CompanionTask;
import java.util.ArrayList;
import java.util.List;

public final class TaskDelegationBuilder {
    public static final int MAX_DELEGATION_DEPTH = 3;

    public DelegationPlan buildDelegation(CompanionTask parent, List<CompanionTask> subtasks) {
        if (parent == null || subtasks == null || subtasks.isEmpty()) {
            return new DelegationPlan("none", List.of(), 0);
        }
        List<String> delegated = new ArrayList<>();
        int depth = 1;
        for (CompanionTask subtask : subtasks) {
            if (subtask == null || delegated.size() >= MAX_DELEGATION_DEPTH) {
                continue;
            }
            delegated.add(subtask.id());
            depth = Math.min(MAX_DELEGATION_DEPTH, depth + 1);
        }
        return new DelegationPlan(parent.id(), delegated, depth);
    }

    public record DelegationPlan(String parentTaskId, List<String> delegatedTaskIds, int depth) {
        public DelegationPlan {
            parentTaskId = parentTaskId == null || parentTaskId.isBlank() ? "none" : parentTaskId;
            delegatedTaskIds = delegatedTaskIds == null ? List.of() : List.copyOf(delegatedTaskIds);
            depth = Math.max(0, Math.min(MAX_DELEGATION_DEPTH, depth));
        }
    }
}
