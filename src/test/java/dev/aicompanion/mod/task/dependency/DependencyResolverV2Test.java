package dev.aicompanion.mod.task.dependency;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.task.CompanionTask;
import dev.aicompanion.mod.task.TaskDependencyGraph;
import java.util.List;
import org.junit.jupiter.api.Test;

final class DependencyResolverV2Test {
    @Test
    void testTopologicalSort() {
        CompanionTask a = new CompanionTask("GATHER_RESOURCE", "a", "test", new JsonObject(), 0L, "");
        CompanionTask b = new CompanionTask("BUILD_STRUCTURE", "b", "test", new JsonObject(), 0L, "");
        TaskDependencyGraph graph = new TaskDependencyGraph();
        graph.addDependency(b.id(), a.id());
        List<CompanionTask> ordered = new DependencyResolverV2().resolveOrder(List.of(a, b), graph);
        assertEquals(a.id(), ordered.getFirst().id());
    }
}
