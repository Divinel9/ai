package dev.aicompanion.mod.memory;

import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class MemoryConfidenceScorerTest {

    @Test
    void testConfidenceScoring() {
        MemoryConfidenceScorer scorer = new MemoryConfidenceScorer();
        MemoryEvent event = new MemoryEvent(MemoryEventType.POINT_OF_INTEREST, "shelter", 4, 0L, BlockPos.ORIGIN);

        float early = scorer.scoreConfidence(event, 100L, 0);
        float verified = scorer.scoreConfidence(event, 100L, 2);

        assertTrue(verified > early);
    }
}
