package dev.aicompanion.mod.task.pipeline;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Optional;

public final class TaskPipeline {
    public static final int MAX_PIPELINE_LENGTH = 10;
    private final Deque<String> pipeline = new ArrayDeque<>();
    private int totalSteps;
    private int completedSteps;

    public boolean build(List<String> taskIds) {
        this.pipeline.clear();
        this.totalSteps = 0;
        this.completedSteps = 0;
        if (taskIds == null || taskIds.isEmpty() || taskIds.size() > MAX_PIPELINE_LENGTH) {
            return false;
        }
        taskIds.stream().filter(taskId -> taskId != null && !taskId.isBlank()).forEach(this.pipeline::addLast);
        this.totalSteps = this.pipeline.size();
        return !this.pipeline.isEmpty();
    }

    public Optional<String> getNext() {
        return Optional.ofNullable(this.pipeline.peekFirst());
    }

    public void markComplete(String taskId) {
        if (taskId != null && taskId.equals(this.pipeline.peekFirst())) {
            this.pipeline.removeFirst();
            this.completedSteps++;
        }
    }

    public boolean isComplete() {
        return this.pipeline.isEmpty();
    }

    public int totalSteps() {
        return this.totalSteps;
    }

    public int completedSteps() {
        return this.completedSteps;
    }

    public String emitStepCode() {
        int nextStep = Math.min(this.totalSteps, this.completedSteps + 1);
        return "task:pipeline_step:step=" + nextStep + ":total=" + this.totalSteps;
    }
}
