package dev.aicompanion.mod.memory;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class MemoryImportanceScorerTest {

    @Test
    void testImportanceScoring() {
        MemoryImportanceScorer scorer = new MemoryImportanceScorer();
        MemoryEvent combat = new MemoryEvent(MemoryEventType.HAZARD, "combat danger", 2, 10L, BlockPos.ORIGIN);
        MemoryEvent routine = new MemoryEvent(MemoryEventType.OBSERVATION, "inventory sorted", 1, 10L, BlockPos.ORIGIN);

        assertTrue(scorer.scoreImportance(combat) > scorer.scoreImportance(routine));
    }

    @Test
    void testRetentionDecision() {
        MemoryImportanceScorer scorer = new MemoryImportanceScorer();

        assertTrue(scorer.shouldRetain(0.9F, 24000L));
        assertFalse(scorer.shouldRetain(0.2F, 240000L));
    }
}
