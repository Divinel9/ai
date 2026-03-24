package dev.aicompanion.mod.task.learning;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

final class SuccessPatternExtractorTest {
    @Test
    void testMiningAtY11Pattern() {
        List<SuccessPattern> patterns = new SuccessPatternExtractor().extractPatterns(
            List.of(
                new ActionOutcome("mine_iron", "y11", true),
                new ActionOutcome("mine_gold", "y11", true),
                new ActionOutcome("mine_redstone", "y11", true)
            ),
            3
        );

        assertEquals("mine", patterns.getFirst().actionFamily());
        assertEquals("y11", patterns.getFirst().contextKey());
    }
}
