package dev.aicompanion.mod.task.planning;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

final class PlanTransitionHandlerTest {
    @Test
    void testSmoothTransition() {
        PlanDag from = new PlanDag(
            List.of(new PlanDag.PlanNode("1", "GATHER_RESOURCE", "gather"), new PlanDag.PlanNode("2", "BUILD_STRUCTURE", "build")),
            List.of(new PlanDag.PlanEdge("1", "2")),
            "build"
        );
        PlanDag to = new PlanDag(
            List.of(new PlanDag.PlanNode("2", "BUILD_STRUCTURE", "build"), new PlanDag.PlanNode("3", "LIGHT_AREA", "light")),
            List.of(new PlanDag.PlanEdge("2", "3")),
            "build"
        );

        assertTrue(new PlanTransitionHandler().transition(from, to, null).smooth());
    }
}
