package dev.aicompanion.mod.task.planning;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

final class AlternativePlanSelectorTest {
    @Test
    void testCheapestSelected() {
        PlanDag cheap = new PlanDag(List.of(new PlanDag.PlanNode("1", "GATHER_RESOURCE", "gather")), List.of(), "gather");
        PlanDag expensive = new PlanDag(
            List.of(new PlanDag.PlanNode("1", "COMBAT", "combat"), new PlanDag.PlanNode("2", "BUILD_STRUCTURE", "build")),
            List.of(new PlanDag.PlanEdge("1", "2")),
            "combat"
        );

        PlanDag selected = new AlternativePlanSelector().selectBest(
            List.of(expensive, cheap),
            new AlternativePlanSelector.SelectionCriteria(1.0f, 1.5f, 1.0f)
        );

        assertEquals("gather", selected.goalType());
    }
}
