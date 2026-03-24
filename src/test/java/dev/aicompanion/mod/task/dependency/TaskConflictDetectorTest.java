package dev.aicompanion.mod.task.dependency;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.task.CompanionTask;
import java.util.List;
import org.junit.jupiter.api.Test;

final class TaskConflictDetectorTest {
    @Test
    void testSameBlockConflict() {
        JsonObject leftParams = new JsonObject();
        leftParams.addProperty("x", 1);
        leftParams.addProperty("y", 64);
        leftParams.addProperty("z", 1);
        JsonObject rightParams = new JsonObject();
        rightParams.addProperty("x", 2);
        rightParams.addProperty("y", 64);
        rightParams.addProperty("z", 2);
        List<TaskConflictDetector.TaskConflict> conflicts = new TaskConflictDetector().detectConflicts(List.of(
            new CompanionTask("BUILD_STRUCTURE", "left", "test", leftParams, 0L, ""),
            new CompanionTask("BUILD_STRUCTURE", "right", "test", rightParams, 0L, "")));
        assertEquals(1, conflicts.size());
    }
}
