package dev.aicompanion.mod.task;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.task.cancel.TaskCancelHandler;
import dev.aicompanion.mod.task.decompose.TaskDecomposer;
import dev.aicompanion.mod.task.delegate.TaskDelegator;
import dev.aicompanion.mod.task.dependency.TaskDependencyGraph;
import dev.aicompanion.mod.task.difficulty.TaskDifficultyAdjuster;
import dev.aicompanion.mod.task.estimation.TaskTimeEstimator;
import dev.aicompanion.mod.task.history.TaskHistory;
import dev.aicompanion.mod.task.interrupt.TaskInterruptManager;
import dev.aicompanion.mod.task.parallel.ParallelTaskExecutor;
import dev.aicompanion.mod.task.progress.TaskProgressReporter;
import dev.aicompanion.mod.task.queue.TaskPriorityQueue;
import dev.aicompanion.mod.task.report.TaskReportGenerator;
import dev.aicompanion.mod.task.retry.TaskRetryPolicy;
import dev.aicompanion.mod.task.scheduler.TaskBatchScheduler;
import dev.aicompanion.mod.task.scheduler.TaskSchedulerV2;
import dev.aicompanion.mod.task.timeout.TaskTimeoutManager;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class TaskSystemPhase51Test {
    @Test
    void dependencyParallelInterruptAndDecomposeWork() {
        TaskDependencyGraph graph = new TaskDependencyGraph();
        graph.addDependency("A", "B");
        graph.markComplete("A");
        assertTrue(graph.getReady().contains("B"));
        assertFalse(graph.isBlocked("B"));

        ParallelTaskExecutor parallel = new ParallelTaskExecutor();
        parallel.submit("mine");
        parallel.submit("guard");
        parallel.submit("build");
        assertEquals(2, parallel.getRunning().size());
        parallel.complete("mine");
        assertEquals(2, parallel.getRunning().size());

        TaskInterruptManager interrupt = new TaskInterruptManager();
        assertTrue(interrupt.interrupt("mine", 30, "retreat").isPresent());
        assertTrue(interrupt.isInterrupted());
        assertTrue(interrupt.resume().isPresent());

        TaskDecomposer decomposer = new TaskDecomposer();
        assertTrue(decomposer.isDecomposable("build_house"));
        assertTrue(decomposer.decompose("build_house").size() >= 5);
    }

    @Test
    void queueTimeoutRetryProgressHistoryEstimateAndBatchWork() {
        TaskPriorityQueue queue = new TaskPriorityQueue();
        queue.enqueue("low", 1);
        queue.enqueue("high", 5);
        assertEquals("high", queue.dequeue().orElseThrow());

        TaskTimeoutManager timeout = new TaskTimeoutManager();
        timeout.startTimer("mine", 0L, TaskTimeoutManager.DEFAULT_TIMEOUT);
        assertTrue(timeout.isTimedOut("mine", 6001L));
        timeout.touchSession("alex", 0L);
        assertTrue(timeout.isSessionExpired("alex", 72000L));
        assertTrue(timeout.shouldCleanupSessions(6000L));
        assertEquals(1, timeout.cleanupIdleSessions(72000L));

        TaskRetryPolicy retry = new TaskRetryPolicy();
        assertTrue(retry.shouldRetry(1));
        assertEquals(400L, retry.getBackoffTicks(3));
        assertFalse(retry.shouldRetry(4));

        TaskProgressReporter progress = new TaskProgressReporter();
        assertTrue(progress.emitProgress("mine", 5, 10).contains("50%"));
        assertTrue(progress.shouldReport(0L, 600L));

        TaskHistory history = new TaskHistory();
        history.record(new TaskHistory.TaskRecord("mine", true, 100L, 1L));
        history.record(new TaskHistory.TaskRecord("mine", true, 200L, 2L));
        history.record(new TaskHistory.TaskRecord("build", false, 300L, 3L));
        assertEquals(200L, new TaskTimeEstimator().estimate("mine", history.getHistory()));

        TaskBatchScheduler batches = new TaskBatchScheduler();
        assertEquals(2, batches.batch(List.of("mine_iron", "mine_gold", "build_house"), Map.of("mine_iron", "mining", "mine_gold", "mining", "build_house", "build")).size());
        assertEquals(TaskStatus.PENDING, TaskStatus.parse("unknown_status"));
        assertEquals(TaskStatus.ACTIVE, TaskStatus.parse("active"));

        TaskSchedulerV2 scheduler = new TaskSchedulerV2();
        TaskSchedulerV2.Schedule schedule = scheduler.createSchedule(
            java.util.stream.IntStream.range(0, 12)
                .mapToObj(index -> new CompanionTask("task_" + index, "", "test", null, index, ""))
                .toList(),
            null,
            0L
        );
        assertEquals(10, schedule.entries().size());
        assertEquals(10, scheduler.maxQueueOperationsPerTick());
    }

    @Test
    void cancelDelegateDifficultyAndReportWork() {
        TaskCancelHandler cancel = new TaskCancelHandler();
        TaskDelegator delegator = new TaskDelegator();
        TaskDifficultyAdjuster difficulty = new TaskDifficultyAdjuster();
        TaskHistory history = new TaskHistory();
        history.record(new TaskHistory.TaskRecord("mine", true, 100L, 1L));
        history.record(new TaskHistory.TaskRecord("mine", true, 200L, 2L));
        history.record(new TaskHistory.TaskRecord("build", false, 300L, 3L));
        TaskReportGenerator.Phase51TaskReport report = new TaskReportGenerator().generate(history.getHistory());

        assertTrue(cancel.emitCode(cancel.cancel("mine", 40, "manual")).contains("progress=40"));
        assertTrue(delegator.shouldDelegate("build", 0.1D, false));
        assertEquals(5, difficulty.getMaxDifficulty(0.9D));
        assertEquals(2, difficulty.getMaxDifficulty(0.3D));
        assertTrue(difficulty.canAccept(3, 0.5D));
        assertEquals(3, report.totalTasks());
        assertTrue(new TaskReportGenerator().toStatusCode(report).contains("successes=2"));
    }
}
