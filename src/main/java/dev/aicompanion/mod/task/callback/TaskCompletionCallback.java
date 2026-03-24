package dev.aicompanion.mod.task.callback;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Queue;

public final class TaskCompletionCallback {
    private static final int MAX_CALLBACKS_PER_TASK = 5;
    private static final int CALLBACK_QUEUE_SIZE = 20;
    private static final long CALLBACK_TIMEOUT_NS = 10_000_000L;
    private static final long FEEDBACK_REQUEST_DELAY_TICKS = 60L;
    private static final long FEEDBACK_TIMEOUT_TICKS = 600L;
    private static final double POSITIVE_FEEDBACK_BOOST = 0.1D;
    private final Map<String, List<Runnable>> callbacks = new LinkedHashMap<>();
    private final Queue<String> registrationOrder = new ArrayDeque<>();
    private final Map<String, FeedbackRequest> feedbackRequests = new LinkedHashMap<>();
    private final Map<String, Double> feedbackBias = new LinkedHashMap<>();

    public void onComplete(String taskId, Runnable callback) {
        if (taskId == null || taskId.isBlank() || callback == null) {
            return;
        }
        List<Runnable> registered = this.callbacks.computeIfAbsent(taskId, ignored -> new ArrayList<>());
        if (registered.size() >= MAX_CALLBACKS_PER_TASK) {
            registered.remove(0);
        }
        registered.add(callback);
        this.registrationOrder.add(taskId);
        while (this.registrationOrder.size() > CALLBACK_QUEUE_SIZE) {
            String expired = this.registrationOrder.remove();
            List<Runnable> runnables = this.callbacks.get(expired);
            if (runnables != null && !runnables.isEmpty()) {
                runnables.remove(0);
                if (runnables.isEmpty()) {
                    this.callbacks.remove(expired);
                }
            }
        }
    }

    public boolean run(String taskId) {
        List<Runnable> callbacksForTask = this.callbacks.remove(taskId);
        if (callbacksForTask == null || callbacksForTask.isEmpty()) {
            return false;
        }
        long deadline = System.nanoTime() + CALLBACK_TIMEOUT_NS;
        for (Runnable callback : callbacksForTask) {
            if (callback == null || System.nanoTime() > deadline) {
                break;
            }
            callback.run();
        }
        return true;
    }

    public void requestFeedback(String taskId, long completedTick) {
        if (taskId == null || taskId.isBlank()) {
            return;
        }
        this.feedbackRequests.put(taskId, new FeedbackRequest(Math.max(0L, completedTick), completedTick + FEEDBACK_REQUEST_DELAY_TICKS));
    }

    public boolean canPromptFeedback(String taskId, long currentTick) {
        FeedbackRequest request = taskId == null ? null : this.feedbackRequests.get(taskId);
        return request != null && currentTick >= request.promptTick() && currentTick - request.completedTick() <= FEEDBACK_TIMEOUT_TICKS;
    }

    public void recordFeedback(String taskId, boolean positive) {
        if (taskId == null || taskId.isBlank()) {
            return;
        }
        this.feedbackBias.merge(taskId, positive ? POSITIVE_FEEDBACK_BOOST : -POSITIVE_FEEDBACK_BOOST, Double::sum);
        this.feedbackRequests.remove(taskId);
    }

    public double feedbackBias(String taskId) {
        return taskId == null || taskId.isBlank() ? 0.0D : this.feedbackBias.getOrDefault(taskId, 0.0D);
    }

    private record FeedbackRequest(long completedTick, long promptTick) {
        private FeedbackRequest {
            completedTick = Math.max(0L, completedTick);
            promptTick = Math.max(completedTick, promptTick);
        }
    }
}
