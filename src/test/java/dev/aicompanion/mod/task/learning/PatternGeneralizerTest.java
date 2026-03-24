package dev.aicompanion.mod.task.learning;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

final class PatternGeneralizerTest {
    @Test
    void testMiningPatternGeneralized() {
        var outcomes = List.of(
            new ActionOutcome("mine_iron", "y11", true),
            new ActionOutcome("mine_gold", "y11", true),
            new ActionOutcome("mine_coal", "y11", false),
            new ActionOutcome("mine_diamond", "y11", true),
            new ActionOutcome("mine_redstone", "y11", true)
        );

        GeneralizedPattern pattern = new PatternGeneralizer().generalize(outcomes, 5).orElseThrow();

        assertEquals("mine", pattern.actionFamily());
        assertEquals("y11", pattern.dominantContext());
    }
}
