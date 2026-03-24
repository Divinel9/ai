package dev.aicompanion.mod.task;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.Test;

final class TaskAdvancedPhase43Test {
    @Test
    void dependencyParallelAndCostHelpersWorkTogether() {
        TaskDependencyGraph graph = new TaskDependencyGraph();
        graph.addDependency("B", "A");
        graph.addDependency("D", "C");

        ParallelTaskExecutor executor = new ParallelTaskExecutor();
        assertEquals(Set.of("A", "C"), executor.getParallelBatches(graph).getFirst());

        TaskCostEstimator estimator = new TaskCostEstimator();
        estimator.recordExecution("build", 100);
        estimator.recordExecution("build", 200);
        estimator.recordExecution("build", 150);
        estimator.recordExecution("build", 180);
        estimator.recordExecution("build", 170);
        assertEquals(160, estimator.estimateCost("build"));
    }

    @Test
    void decompositionInterruptSummaryLogRetryRollbackAndSchedulerStayStable() {
        TaskDecomposer decomposer = new TaskDecomposer();
        assertEquals(List.of("gather_wood", "craft_planks", "place_walls", "place_roof", "place_door"), decomposer.decompose("build_house"));

        TaskInterruptHandler interruptHandler = new TaskInterruptHandler();
        assertTrue(interruptHandler.interrupt("build_house", "hostile").startsWith("task:interrupt:build_house"));
        assertEquals("build_house", interruptHandler.resume().orElseThrow());

        TaskResultSummary summary = new TaskResultSummary();
        assertEquals(
            "task:summary:completed=3:failed=1:ticks=75",
            summary.summarize(List.of(
                new TaskResultSummary.TaskResult("a", "completed", 10, ""),
                new TaskResultSummary.TaskResult("b", "completed", 20, ""),
                new TaskResultSummary.TaskResult("c", "completed", 15, ""),
                new TaskResultSummary.TaskResult("d", "failed", 30, "")
            ))
        );

        TaskExecutionLog log = new TaskExecutionLog();
        log.log("build", "start", 10L);
        assertEquals(1, log.getLog("build").size());

        TaskRetryPolicy retryPolicy = new TaskRetryPolicy();
        retryPolicy.recordRetry("build");
        assertEquals(200, retryPolicy.getRetryDelay("build"));

        AtomicBoolean rolledBack = new AtomicBoolean(false);
        TaskRollbackHandler rollbackHandler = new TaskRollbackHandler();
        rollbackHandler.registerRollback("build", () -> rolledBack.set(true));
        assertEquals("task:rollback:build", rollbackHandler.rollback("build"));
        assertTrue(rolledBack.get());

        TaskScheduler scheduler = new TaskScheduler();
        assertTrue(scheduler.schedule("build", 100L));
        assertEquals(List.of("build"), scheduler.getReadyTasks(150L));
    }

    @Test
    void companionTaskAndQueueExposeStructuredSummaries() {
        CompanionTask task = new CompanionTask("BUILD_STRUCTURE", "build", "test", new JsonObject(), 10L, "");
        task.markCompleted(50L, "build:complete:5");
        assertEquals(40, task.executionTicks());
        assertEquals("completed", task.toTaskResult().status());

        CompanionTaskQueue queue = new CompanionTaskQueue();
        queue.enqueue(new CompanionTask("BUILD_STRUCTURE", "build", "test", new JsonObject(), 0L, ""));
        queue.markHeadActive(1L);
        queue.completeHead(10L, "done");
        assertTrue(queue.summarizeHistory().startsWith("task:summary:completed=1"));
    }
}
