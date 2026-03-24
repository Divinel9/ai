package dev.aicompanion.mod.task.planning;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

final class PlanComparatorTest {
    @Test
    void testDiffDetectsAddedTask() {
        PlanDag left = new PlanDag(List.of(new PlanDag.PlanNode("1", "DIG_TERRAIN", "mine")), List.of(), "dig");
        PlanDag right = new PlanDag(List.of(
            new PlanDag.PlanNode("1", "DIG_TERRAIN", "mine"),
            new PlanDag.PlanNode("2", "GATHER_RESOURCE", "collect")), List.of(), "dig");
        PlanComparator.PlanDiff diff = new PlanComparator().compare(left, right);
        assertEquals(1, diff.addedTasks().size());
    }
}
