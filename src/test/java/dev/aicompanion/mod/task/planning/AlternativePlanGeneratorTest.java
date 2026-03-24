package dev.aicompanion.mod.task.planning;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

final class AlternativePlanGeneratorTest {
    @Test
    void testTwoAlternativesGenerated() {
        PlanDag original = new PlanDag(
            List.of(
                new PlanDag.PlanNode("1", "GATHER_RESOURCE", "gather"),
                new PlanDag.PlanNode("2", "BUILD_STRUCTURE", "build"),
                new PlanDag.PlanNode("3", "LIGHT_AREA", "light")
            ),
            List.of(new PlanDag.PlanEdge("1", "2"), new PlanDag.PlanEdge("2", "3")),
            "build"
        );

        assertEquals(2, new AlternativePlanGenerator().generateAlternatives(original, 2).size());
    }
}
