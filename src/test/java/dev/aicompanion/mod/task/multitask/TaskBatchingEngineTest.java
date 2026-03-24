package dev.aicompanion.mod.task.multitask;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.task.CompanionTask;
import java.util.List;
import org.junit.jupiter.api.Test;

final class TaskBatchingEngineTest {
    @Test
    void testMiningTasksBatched() {
        List<TaskBatch> batches = new TaskBatchingEngine().createBatches(
            List.of(
                new CompanionTask("MINE", "iron", "test", new JsonObject(), 0L, ""),
                new CompanionTask("MINE", "coal", "test", new JsonObject(), 0L, "")
            )
        );

        assertEquals(1, batches.size());
    }
}
