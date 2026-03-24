package dev.aicompanion.mod.task.learning;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.task.CompanionTask;
import dev.aicompanion.mod.task.FailureReason;
import org.junit.jupiter.api.Test;

final class FailureRootCauseAnalyzerTest {
    @Test
    void testToolBreakageCause() {
        CompanionTask task = new CompanionTask("MINE_BLOCK", "mine iron", "test", new JsonObject(), 0L, "pickaxe broke");

        RootCause cause = new FailureRootCauseAnalyzer().analyze(task, FailureReason.TOOL_BROKEN, java.util.Map.of("detail", "pickaxe durability"));

        assertEquals(RootCause.Category.CAPABILITY, cause.category());
        assertEquals("pickaxe durability", cause.evidence());
    }
}
