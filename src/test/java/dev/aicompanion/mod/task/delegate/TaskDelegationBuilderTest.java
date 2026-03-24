package dev.aicompanion.mod.task.delegate;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.task.CompanionTask;
import java.util.List;
import org.junit.jupiter.api.Test;

final class TaskDelegationBuilderTest {
    @Test
    void testSubtaskDelegation() {
        CompanionTask parent = new CompanionTask("BUILD_STRUCTURE", "build_house", "test", new JsonObject(), 0L, "");
        CompanionTask child = new CompanionTask("GATHER_RESOURCE", "gather_wood", "test", new JsonObject(), 0L, "");
        TaskDelegationBuilder.DelegationPlan plan = new TaskDelegationBuilder().buildDelegation(parent, List.of(child));
        assertEquals(1, plan.delegatedTaskIds().size());
    }
}
