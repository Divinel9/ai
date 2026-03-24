package dev.aicompanion.mod.task.condition;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.task.CompanionTask;
import org.junit.jupiter.api.Test;

final class PlanBranchNodeTest {
    @Test
    void testTrueBranchSelected() {
        CompanionTask thenTask = new CompanionTask("BUILD_STRUCTURE", "build", "test", new JsonObject(), 0L, "");
        CompanionTask elseTask = new CompanionTask("WAIT", "wait", "test", new JsonObject(), 0L, "");
        CompanionTask selected = new PlanBranchNode().evaluate(new PlanBranchNode.PlanCondition(true), thenTask, elseTask);
        assertEquals("BUILD_STRUCTURE", selected.actionId());
    }
}
