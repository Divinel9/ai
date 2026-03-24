package dev.aicompanion.mod.task.planning;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.task.CompanionTask;
import dev.aicompanion.mod.task.FailureReason;
import java.util.List;
import org.junit.jupiter.api.Test;

final class PlanFailureAdapterTest {
    @Test
    void testAlternativePathOnBlockedRoute() {
        CompanionTask failed = new CompanionTask("MOVE_TO", "walk", "test", new JsonObject(), 0L, "");
        PlanDag dag = new PlanDag(List.of(new PlanDag.PlanNode(failed.id(), failed.actionId(), failed.goal())), List.of(), "generic");
        PlanDag adapted = new PlanFailureAdapter().adaptOnFailure(dag, failed, FailureReason.BLOCKED);
        assertEquals("REPATH", adapted.nodes().getLast().actionId());
    }
}
