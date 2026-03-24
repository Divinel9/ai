package dev.aicompanion.mod.memory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class MemoryRelevanceScorerTest {

    @Test
    void testRelevanceScoring() {
        MemoryRelevanceScorer scorer = new MemoryRelevanceScorer();
        MemoryEvent nearMine = new MemoryEvent(MemoryEventType.OBSERVATION, "mine diamond ore", 4, 90L, new BlockPos(2, 64, 2));
        MemoryEvent farBuild = new MemoryEvent(MemoryEventType.OBSERVATION, "build cabin", 2, 10L, new BlockPos(80, 64, 80));

        float nearScore = scorer.scoreRelevance(nearMine, "mine", BlockPos.ORIGIN, 100L);
        float farScore = scorer.scoreRelevance(farBuild, "mine", BlockPos.ORIGIN, 100L);

        assertTrue(nearScore > farScore);
    }

    @Test
    void testLlmContextSelection() {
        MemoryRelevanceScorer scorer = new MemoryRelevanceScorer();
        List<MemoryEvent> selected = scorer.selectForLlmContext(List.of(
            new MemoryEvent(MemoryEventType.OBSERVATION, "build cabin", 2, 10L, new BlockPos(40, 64, 40)),
            new MemoryEvent(MemoryEventType.OBSERVATION, "mine diamond ore", 4, 90L, new BlockPos(2, 64, 2))
        ), "mine", BlockPos.ORIGIN, 100L, 1);

        assertEquals(1, selected.size());
        assertTrue(selected.getFirst().summary().contains("mine"));
    }
}
