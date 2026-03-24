package dev.aicompanion.mod.memory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.memory.learning.BehaviorSequenceLearner;
import dev.aicompanion.mod.memory.learning.DangerAvoidanceLearner;
import dev.aicompanion.mod.memory.learning.ResourceDepletionLearner;
import dev.aicompanion.mod.memory.learning.SpatialPatternLearner;
import dev.aicompanion.mod.memory.learning.TemporalPatternLearner;
import java.util.List;
import java.util.Map;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

class MemoryLearningSuiteTest {
    @Test
    void learnsTemporalPatternBySlot() {
        List<MemoryEvent> events = List.of(
            new MemoryEvent(MemoryEventType.COMBAT, "combat:a", 2, 13000L, BlockPos.ORIGIN),
            new MemoryEvent(MemoryEventType.COMBAT, "combat:b", 2, 15000L, BlockPos.ORIGIN),
            new MemoryEvent(MemoryEventType.COMBAT, "combat:c", 2, 17000L, BlockPos.ORIGIN)
        );
        Map<Integer, Integer> pattern = TemporalPatternLearner.learnTimePattern(events, "combat");
        assertEquals(3, pattern.get(3));
    }

    @Test
    void learnsSpatialClustersAndSequences() {
        List<MemoryEvent> events = List.of(
            new MemoryEvent(MemoryEventType.OBSERVATION, "iron", 1, 1L, new BlockPos(10, 0, 10)),
            new MemoryEvent(MemoryEventType.OBSERVATION, "iron", 1, 2L, new BlockPos(12, 0, 12)),
            new MemoryEvent(MemoryEventType.OBSERVATION, "iron", 1, 3L, new BlockPos(14, 0, 14))
        );
        assertFalse(SpatialPatternLearner.learnSpatialPattern(events, "observation").isEmpty());
        assertTrue(BehaviorSequenceLearner.learnSequence(List.of(
            "mine", "smelt", "build", "mine", "smelt", "build", "mine", "smelt", "build"
        )).containsKey("mine>smelt>build"));
    }

    @Test
    void learnsDangerAndDepletionStatuses() {
        BlockPos hazard = new BlockPos(5, 10, 5);
        List<MemoryEvent> events = List.of(
            new MemoryEvent(MemoryEventType.HAZARD, "creeper danger", 3, 100L, hazard),
            new MemoryEvent(MemoryEventType.HAZARD, "creeper danger", 3, 200L, hazard),
            new MemoryEvent(MemoryEventType.HAZARD, "creeper danger", 3, 300L, hazard)
        );
        assertTrue(DangerAvoidanceLearner.learnDangerAvoidance(events, hazard, "creeper", 500L).contains("memory:avoid"));
        assertTrue(ResourceDepletionLearner.learnDepletion(hazard, "iron", 5).contains("depleted"));
    }
}
