package dev.aicompanion.mod.task.planning;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.task.CompanionTask;
import java.util.List;
import org.junit.jupiter.api.Test;

final class PlanDagGeneratorTest {
    @Test
    void testHouseBuildDag() {
        PlanDag dag = new PlanDagGenerator().generateDag("build house", List.of(
            new CompanionTask("BUILD_STRUCTURE", "build walls", "test", new JsonObject(), 0L, ""),
            new CompanionTask("GATHER_RESOURCE", "gather wood", "test", new JsonObject(), 0L, "")));

        assertEquals(1, dag.nodes().size());
        assertEquals("BUILD_STRUCTURE", dag.nodes().getFirst().actionId());
    }
}
