package dev.aicompanion.mod.task.planning;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

final class PlanComposerTest {
    @Test
    void testTwoSubPlansComposed() {
        PlanDag a = new PlanDag(List.of(new PlanDag.PlanNode("a", "GATHER_RESOURCE", "gather")), List.of(), "gather");
        PlanDag b = new PlanDag(List.of(new PlanDag.PlanNode("b", "BUILD_STRUCTURE", "build")), List.of(), "build");

        PlanDag composed = new PlanComposer().compose(
            List.of(a, b),
            List.of(new PlanComposer.TaskDependency("a", "b"))
        );

        assertEquals(2, composed.nodes().size());
    }
}
