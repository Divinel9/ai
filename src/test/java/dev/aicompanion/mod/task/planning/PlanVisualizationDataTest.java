package dev.aicompanion.mod.task.planning;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

final class PlanVisualizationDataTest {
    @Test
    void testDagToStatusCode() {
        String status = new PlanVisualizationData().toStatusCode(new PlanDag(
            List.of(new PlanDag.PlanNode("1", "BUILD_STRUCTURE", "build")),
            List.of(),
            "build"));
        assertTrue(status.startsWith("task:plan_dag:"));
    }
}
