package dev.aicompanion.mod.task;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.task.cancel.TaskCancelHandler;
import dev.aicompanion.mod.task.condition.ConditionalTaskRunner;
import dev.aicompanion.mod.task.decompose.TaskDecomposer;
import dev.aicompanion.mod.task.estimation.TaskTimeEstimator;
import dev.aicompanion.mod.task.evaluation.TaskResultEvaluator;
import dev.aicompanion.mod.task.group.TaskGroup;
import dev.aicompanion.mod.task.history.TaskHistory;
import dev.aicompanion.mod.task.interrupt.TaskInterruptManager;
import dev.aicompanion.mod.task.pipeline.TaskPipeline;
import dev.aicompanion.mod.task.stats.TaskStatistics;
import java.util.List;
import org.junit.jupiter.api.Test;

final class TaskOrchestrationContinuationTest {
    @Test
    void cancelEtaAndInterruptStayStructured() {
        CompanionTask task = new CompanionTask("BUILD_STRUCTURE", "build", "test", new JsonObject(), 0L, "");
        task.setMaxDurationTicks(200L);
        task.markActive(50L);

        TaskCancelHandler cancelHandler = new TaskCancelHandler();
        TaskTimeEstimator estimator = new TaskTimeEstimator();
        TaskInterruptManager interruptManager = new TaskInterruptManager();

        assertTrue(cancelHandler.emitCode(cancelHandler.cancel(task, 40, "manual")).contains("task:cancelled:name=BUILD_STRUCTURE"));
        assertTrue(estimator.emitRemaining(task.actionId(), estimator.estimateRemaining(task)).contains("task:eta:name=build_structure"));
        assertTrue(interruptManager.interrupt("build", 40, "combat", 123L).isPresent());
        assertEquals("task:interrupted:name=build:reason=enemy", interruptManager.emitCode("build", "enemy"));
    }

    @Test
    void conditionGroupPipelineAndDecomposeWorkTogether() {
        CompanionTask task = new CompanionTask("BUILD_STRUCTURE", "build", "test", new JsonObject(), 0L, "");
        ConditionalTaskRunner runner = new ConditionalTaskRunner();
        runner.addCondition(task, ConditionalTaskRunner.TaskCondition.DAYTIME_ONLY);
        assertTrue(runner.isRunnable(task, 6000L, true, true, true));
        assertFalse(runner.isRunnable(task, 18000L, true, true, true));

        TaskGroup group = new TaskGroup("build_chain");
        group.addTask("gather");
        group.addTask("build");
        group.markCompleted("gather");
        group.markCompleted("build");
        assertTrue(group.isComplete());
        assertEquals("task:group_complete:name=build_chain:tasks=2", group.emitCompleteCode());

        TaskPipeline pipeline = new TaskPipeline();
        assertTrue(pipeline.build(List.of("gather", "build", "validate")));
        assertEquals("task:pipeline_step:step=1:total=3", pipeline.emitStepCode());
        pipeline.markComplete("gather");
        assertEquals("task:pipeline_step:step=2:total=3", pipeline.emitStepCode());

        TaskDecomposer decomposer = new TaskDecomposer();
        assertEquals(5, decomposer.decomposeToTasks("build_house", 0L, "test").size());
    }

    @Test
    void statisticsAndEvaluationUseStructuredTaskHistory() {
        TaskHistory history = new TaskHistory();
        history.record(new TaskHistory.TaskRecord("mine", "completed", 100L, 1L, ""));
        history.record(new TaskHistory.TaskRecord("mine", "failed", 300L, 2L, "timeout"));
        history.record(new TaskHistory.TaskRecord("mine", "completed", 200L, 3L, ""));

        TaskStatistics statistics = new TaskStatistics();
        assertEquals(150L, statistics.getAverageCompletionTime("mine", history.getHistory()));
        assertEquals(2.0f / 3.0f, statistics.getSuccessRate("mine", history.getHistory()));

        CompanionTask task = new CompanionTask("BUILD_STRUCTURE", "build", "test", new JsonObject(), 0L, "");
        task.markCompleted(100L, "done");
        assertTrue(new TaskResultEvaluator().toStatusCode(new TaskResultEvaluator().evaluate(task)).contains("task:result:id=BUILD_STRUCTURE"));
    }
}
