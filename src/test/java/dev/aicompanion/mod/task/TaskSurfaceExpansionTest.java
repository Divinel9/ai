package dev.aicompanion.mod.task;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import dev.aicompanion.mod.ai.CompanionPerceptionSnapshot;
import dev.aicompanion.mod.task.auto.AutoCombatTask;
import dev.aicompanion.mod.task.history.TaskHistory;
import java.util.Set;
import org.junit.jupiter.api.Test;

final class TaskSurfaceExpansionTest {
    @Test
    void priorityDependencyAndRetrySurfacesProduceStructuredCodes() {
        JsonObject params = new JsonObject();
        params.addProperty("resource", "oak_log");
        params.addProperty("amount", 3);
        JsonArray dependencies = new JsonArray();
        dependencies.add("axe_ready");
        dependencies.add("path_clear");
        params.add("depends_on", dependencies);
        CompanionTask task = new CompanionTask("AUTO_GATHER", "collect_logs", "test", params, 100L, "requested");
        task.setMaxRetries(2);
        task.markFailed(140L, "resource_missing");

        TaskPriorityEngine priorityEngine = new TaskPriorityEngine();
        TaskDependencyResolver dependencyResolver = new TaskDependencyResolver();
        TaskRetryPolicy retryPolicy = new TaskRetryPolicy();
        TaskHistory history = new TaskHistory();
        history.record(new TaskHistory.TaskRecord("gather-1", "failed", 40L, 140L, "resource_missing"));

        assertEquals(
            "task:priority_engine:task=auto_gather:oak_log:priority=normal",
            priorityEngine.statusCode(task, CompanionPerceptionSnapshot.empty())
        );
        assertEquals(
            "task:dependency:required=2:unresolved=1:ready=false:missing=path_clear",
            dependencyResolver.evaluate(task, Set.of("axe_ready")).summary()
        );
        assertEquals(
            "task:retry:allowed=true:delay=100:category=resource",
            retryPolicy.decide(task, history).statusCode()
        );
    }

    @Test
    void autoTaskAndProgressNotifierStayStructured() {
        CompanionTask task = new AutoCombatTask().create(200L, "zombie");
        TaskProgressNotifier.ProgressUpdate update = new TaskProgressNotifier().describe(task, null, 300L);
        TaskTimeEstimator estimator = new TaskTimeEstimator();

        assertEquals("AUTO_COMBAT", task.actionId());
        assertEquals(200L, estimator.estimateTicks(task, null));
        assertEquals("task:progress:task=auto_combat:zombie:percent=50:remaining=100", update.statusCode());
        assertTrue(update.message().contains("50%"));
    }
}
