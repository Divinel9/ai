package dev.aicompanion.mod.task;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.task.debug.TaskDebugger;
import dev.aicompanion.mod.task.delegate.TaskDelegator;
import dev.aicompanion.mod.task.dependency.TaskDependencyGraph;
import dev.aicompanion.mod.task.dependency.TaskDependencyResolver;
import dev.aicompanion.mod.task.distributed.TaskDistributor;
import dev.aicompanion.mod.task.monitoring.TaskExecutionMonitor;
import dev.aicompanion.mod.task.negotiation.TaskNegotiator;
import dev.aicompanion.mod.task.optimization.TaskRefactorer;
import dev.aicompanion.mod.task.parallel.ParallelTaskExecutor;
import dev.aicompanion.mod.task.progress.TaskProgressReporter;
import dev.aicompanion.mod.task.queue.TaskPriorityQueue;
import dev.aicompanion.mod.task.scheduler.TaskBatchScheduler;
import dev.aicompanion.mod.task.sla.TaskSlaTracker;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

final class TaskExecutionSurfaceContinuationTest {
    @Test
    void dependencyQueueAndStatusSurfaceSupportSchedulingRuntime() {
        TaskDependencyGraph graph = new TaskDependencyGraph();
        assertTrue(graph.addDependency("gather", "build"));
        assertFalse(graph.addDependency("build", "gather"));
        graph.markComplete("gather");
        assertEquals(List.of("gather", "build"), graph.topologicalOrder());

        CompanionTask build = new CompanionTask("BUILD_STRUCTURE", "build", "test", new JsonObject(), 0L, "");
        CompanionTask gather = new CompanionTask("GATHER", "gather", "test", new JsonObject(), 0L, "");
        TaskDependencyResolver resolver = new TaskDependencyResolver();
        assertEquals(0, resolver.getExecutable(graph, List.of(build, gather)).size());

        TaskPriorityQueue queue = new TaskPriorityQueue();
        queue.enqueue("build", 1);
        queue.enqueue("observe", 2);
        assertTrue(queue.reprioritize("build", TaskPriority.CRITICAL));
        assertEquals("build", queue.dequeue().orElseThrow());

        assertTrue(TaskStatus.canTransition(TaskStatus.PENDING, TaskStatus.ACTIVE));
        assertFalse(TaskStatus.canTransition(TaskStatus.COMPLETED, TaskStatus.ACTIVE));
    }

    @Test
    void executionMonitorSlaProgressAndParallelStayStructured() {
        TaskExecutionMonitor monitor = new TaskExecutionMonitor();
        monitor.startMonitoring("build", 0L);
        monitor.recordProgress("build", 10, 20L);
        assertTrue(monitor.detectStuck("build", 221L));
        assertEquals("task:stuck_detected:name=build:no_progress_ticks=201", monitor.emitStuckCode("build", 201L));

        TaskSlaTracker sla = new TaskSlaTracker();
        sla.setSla("build", 100L);
        assertEquals("task:sla_violation:name=build:expected=100:actual=140", sla.emitViolation("build", 100L, 140L));

        TaskProgressReporter progress = new TaskProgressReporter();
        assertEquals("task:progress:name=build:pct=50:eta=80", progress.emitProgress("build", 5, 10, 80L));

        ParallelTaskExecutor parallel = new ParallelTaskExecutor();
        parallel.submit("a");
        parallel.submit("b");
        parallel.submit("c");
        assertEquals(2, parallel.getRunning().size());
        assertEquals(1, parallel.getWaitingCount());
        assertEquals("task:parallel_complete:batch=3:success=2:failed=1", parallel.emitBatchCode(3, 2, 1));
        assertEquals("lead", parallel.assignTeamTask("raid", List.of("alpha", "beta", "gamma"), 0L).roles().get("alpha"));
        assertTrue(parallel.shouldSyncTeamTask("raid", 20L));
        assertTrue(parallel.isRoleAssignmentExpired("raid", 101L));
    }

    @Test
    void queueOverflowDebugDistributionOptimizationAndLoggingWork() {
        CompanionTaskQueue queue = new CompanionTaskQueue();
        for (int i = 0; i < 21; i++) {
            queue.enqueue(new CompanionTask("TASK_" + i, "goal", "test", new JsonObject(), i, ""));
        }
        assertTrue(queue.lastQueueSignal().startsWith("task:queue_overflow:dropped="));

        TaskExecutionLog log = new TaskExecutionLog();
        log.log("build", "start", "ok", 10L);
        assertEquals("task:log:name=build:event=start", log.toStatusCode("build", "start"));

        CompanionTask task = new CompanionTask("BUILD_STRUCTURE", "build", "test", new JsonObject(), 0L, "");
        task.markActive(50L);
        assertTrue(new TaskDebugger().dumpState(task).contains("state=active"));

        TaskDelegator delegator = new TaskDelegator();
        assertEquals("alex", delegator.chooseDelegate(List.of("alex", "sam"), Map.of("alex", 0.8D, "sam", 0.6D)).orElseThrow());

        TaskBatchScheduler batchScheduler = new TaskBatchScheduler();
        assertEquals(2, batchScheduler.batchTasks(List.of(
            new CompanionTask("BUILD_STRUCTURE", "build", "test", new JsonObject(), 0L, ""),
            new CompanionTask("OBSERVE_WORLD", "observe", "test", new JsonObject(), 0L, "")
        )).size());

        TaskDistributor distributor = new TaskDistributor();
        assertEquals(2, distributor.distribute(List.of(
            new CompanionTask("BUILD_STRUCTURE", "build", "test", new JsonObject(), 0L, ""),
            new CompanionTask("OBSERVE_WORLD", "observe", "test", new JsonObject(), 0L, "")
        )).size());

        TaskCostEstimator estimator = new TaskCostEstimator();
        assertEquals(0, estimator.estimateCost(task).resourceUnits());

        TaskNegotiator negotiator = new TaskNegotiator();
        assertEquals("task:negotiate:original=build:suggested=retreat", negotiator.emitNegotiationCode("build", "retreat"));

        TaskRefactorer refactorer = new TaskRefactorer();
        assertEquals(2, refactorer.optimize(List.of(
            new CompanionTask("OBSERVE_WORLD", "observe", "test", new JsonObject(), 2L, ""),
            new CompanionTask("BUILD_STRUCTURE", "build", "test", new JsonObject(), 1L, "")
        )).size());
    }
}
