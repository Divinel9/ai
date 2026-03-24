package dev.aicompanion.mod.task;

import java.util.List;

public final class TaskChainBuilder {
    public TaskChain buildSequential(List<CompanionTask> tasks) {
        List<CompanionTask> safeTasks = TaskSurfaceSupport.safeTasks(tasks);
        return new TaskChain(safeTasks, "task:chain:length=" + safeTasks.size() + ":mode=sequential");
    }

    public void register(CompanionTaskQueue queue, TaskChain chain) {
        if (queue == null || chain == null || chain.tasks().size() < 2) {
            return;
        }
        for (int index = 0; index < chain.tasks().size() - 1; index++) {
            CompanionTask current = chain.tasks().get(index);
            CompanionTask next = chain.tasks().get(index + 1);
            queue.registerChain(current.actionId(), next);
        }
    }

    public record TaskChain(List<CompanionTask> tasks, String statusCode) {
        public TaskChain {
            tasks = tasks == null ? List.of() : List.copyOf(tasks);
            statusCode = statusCode == null ? "" : statusCode;
        }

        public String summary() {
            return this.statusCode + ":head=" + (this.tasks.isEmpty() ? "none" : this.tasks.get(0).actionId());
        }
    }
}
