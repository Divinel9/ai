package dev.aicompanion.mod.task.planning;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

final class SubPlanExtractorTest {
    @Test
    void testExtractMiningSubPlan() {
        PlanDag dag = new PlanDag(
            List.of(
                new PlanDag.PlanNode("gather", "GATHER_RESOURCE", "gather"),
                new PlanDag.PlanNode("mine", "MINE_ORE", "mine"),
                new PlanDag.PlanNode("build", "BUILD_STRUCTURE", "build")
            ),
            List.of(
                new PlanDag.PlanEdge("gather", "mine"),
                new PlanDag.PlanEdge("mine", "build")
            ),
            "mixed"
        );

        PlanDag subPlan = new SubPlanExtractor().extractSubPlan(dag, "mine");

        assertEquals(3, subPlan.nodes().size());
    }
}
