package dev.aicompanion.mod.task.analysis;

import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.task.planning.PlanDag;
import java.util.List;
import org.junit.jupiter.api.Test;

final class PlanComplexityScorerTest {
    @Test
    void testSimpleMiningLowScore() {
        int score = new PlanComplexityScorer().scoreComplexity(
            new PlanDag(List.of(new PlanDag.PlanNode("1", "DIG_TERRAIN", "mine")), List.of(), "mine"));
        assertTrue(score < PlanComplexityScorer.COMPLEXITY_HIGH_THRESHOLD);
    }
}
