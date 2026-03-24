package dev.aicompanion.mod.task.optimization;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.aicompanion.mod.task.planning.PlanDag;
import java.util.List;
import org.junit.jupiter.api.Test;

final class PlanOptimizerTest {
    @Test
    void testTimeOptimization() {
        PlanDag dag = new PlanDag(List.of(
            new PlanDag.PlanNode("1", "LONG_ACTION_NAME", "slow"),
            new PlanDag.PlanNode("2", "GO", "fast")), List.of(), "generic");
        PlanDag optimized = new PlanOptimizer().optimize(dag, PlanOptimizer.OptimizationGoal.TIME);
        assertEquals("GO", optimized.nodes().getFirst().actionId());
    }
}
