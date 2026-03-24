package dev.aicompanion.mod.task.planning;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

final class PlanMergeEngineTest {
    @Test
    void testTwoMiningPlansMerged() {
        PlanDag a = new PlanDag(List.of(new PlanDag.PlanNode("1", "DIG_TERRAIN", "mine")), List.of(), "dig");
        PlanDag b = new PlanDag(List.of(new PlanDag.PlanNode("2", "DIG_TERRAIN", "mine"), new PlanDag.PlanNode("3", "GATHER_RESOURCE", "collect")), List.of(), "dig");
        PlanDag merged = new PlanMergeEngine().merge(a, b);
        assertEquals(2, merged.nodes().size());
    }
}
