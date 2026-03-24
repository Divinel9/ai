package dev.aicompanion.mod.task.learning;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

final class FailurePatternExtractorV2Test {
    @Test
    void testNightMiningFailPattern() {
        List<FailurePattern> patterns = new FailurePatternExtractorV2().extractPatterns(
            List.of(
                new ActionOutcome("mine_iron", "night", false),
                new ActionOutcome("mine_gold", "night", false)
            ),
            2
        );

        assertEquals("mine", patterns.getFirst().actionFamily());
        assertEquals("night", patterns.getFirst().contextKey());
    }
}
