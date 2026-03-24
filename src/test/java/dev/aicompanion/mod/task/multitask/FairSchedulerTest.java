package dev.aicompanion.mod.task.multitask;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.task.CompanionTask;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

final class FairSchedulerTest {
    @Test
    void testLeastRunTaskSelected() {
        CompanionTask a = new CompanionTask("A", "a", "test", new JsonObject(), 0L, "");
        CompanionTask b = new CompanionTask("B", "b", "test", new JsonObject(), 0L, "");

        CompanionTask selected = new FairScheduler().selectFairNext(List.of(a, b), Map.of(a.id(), 50L, b.id(), 10L));

        assertEquals(b.id(), selected.id());
    }
}
