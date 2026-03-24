package dev.aicompanion.mod.task.quality;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.task.CompanionTask;
import java.util.List;
import org.junit.jupiter.api.Test;

final class PreExecutionValidatorTest {
    @Test
    void testMissingToolIssue() {
        JsonObject params = new JsonObject();
        params.addProperty("required_tool", "pickaxe");
        params.addProperty("available_tool", "axe");
        CompanionTask task = new CompanionTask("MINE", "mine", "test", params, 0L, "");

        List<PreExecutionValidator.ValidationIssue> issues =
            new PreExecutionValidator().validateBeforeExecution(task, null, null);

        assertTrue(issues.stream().anyMatch(issue -> "missing_tool".equals(issue.code())));
    }
}
