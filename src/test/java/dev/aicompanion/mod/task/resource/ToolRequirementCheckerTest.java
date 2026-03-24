package dev.aicompanion.mod.task.resource;

import static org.junit.jupiter.api.Assertions.assertFalse;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.task.CompanionTask;
import org.junit.jupiter.api.Test;

final class ToolRequirementCheckerTest {
    @Test
    void testPickaxeRequired() {
        JsonObject params = new JsonObject();
        params.addProperty("required_tool", "pickaxe");
        CompanionTask task = new CompanionTask("DIG_TERRAIN", "mine", "test", params, 0L, "");
        assertFalse(new ToolRequirementChecker().checkTools(task, null).available());
    }
}
