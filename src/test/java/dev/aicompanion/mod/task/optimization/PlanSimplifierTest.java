package dev.aicompanion.mod.task.optimization;

import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.task.planning.PlanDag;
import java.util.List;
import org.junit.jupiter.api.Test;

final class PlanSimplifierTest {
    @Test
    void testReduceComplexity() {
        PlanDag dag = new PlanDag(List.of(
            new PlanDag.PlanNode("1", "A", "a"),
            new PlanDag.PlanNode("2", "B", "b"),
            new PlanDag.PlanNode("3", "C", "c"),
            new PlanDag.PlanNode("4", "D", "d")), List.of(), "generic");
        assertTrue(new PlanSimplifier().simplify(dag, 10).nodeCount() < dag.nodeCount());
    }
}
