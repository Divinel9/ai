package dev.aicompanion.mod.task.analysis;

import static org.junit.jupiter.api.Assertions.assertFalse;

import dev.aicompanion.mod.task.planning.PlanDag;
import java.util.List;
import org.junit.jupiter.api.Test;

final class PlanRiskAssessorTest {
    @Test
    void testNetherPlanHighRisk() {
        PlanDag dag = new PlanDag(List.of(new PlanDag.PlanNode("1", "EXPLORE", "explore")), List.of(), "nether_explore");

        assertFalse(new PlanRiskAssessor().assessRisk(dag, null, null).acceptable());
    }
}
