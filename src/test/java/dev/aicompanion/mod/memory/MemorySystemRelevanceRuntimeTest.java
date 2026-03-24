package dev.aicompanion.mod.memory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class MemorySystemRelevanceRuntimeTest {

    @Test
    void selectsRelevantMemoriesForContext() {
        MemorySystem system = new MemorySystem();
        system.record(MemoryEventType.OBSERVATION, "build cabin", 2, 10L, new BlockPos(40, 64, 40));
        system.record(MemoryEventType.OBSERVATION, "mine diamond ore", 4, 90L, new BlockPos(2, 64, 2));

        List<MemoryEvent> selected = system.selectMemoriesForLlmContext("mine", BlockPos.ORIGIN, 100L, 1);

        assertEquals(1, selected.size());
        assertTrue(selected.getFirst().summary().contains("mine"));
    }

    @Test
    void compressesOldMemoriesAndReturnsCompressedCache() {
        MemorySystem system = new MemorySystem();
        system.record(MemoryEventType.OBSERVATION, "old:a", 1, 0L, BlockPos.ORIGIN);
        system.record(MemoryEventType.OBSERVATION, "old:b", 1, 10L, BlockPos.ORIGIN);

        List<MemoryEvent> compressed = system.compressOldMemories(200000L, 144000L);

        assertFalse(compressed.isEmpty());
        assertFalse(system.getCompressedMemories(1).isEmpty());
    }

    @Test
    void triggersAssociationTopicsAndFeedbackAdjustment() {
        MemorySystem system = new MemorySystem();
        system.record(MemoryEventType.HAZARD, "combat danger", 4, 10L, BlockPos.ORIGIN);
        system.recordPlayerFeedback("gather_wood", true, 20L);

        List<String> topics = system.triggerAssociationTopics("combat", BlockPos.ORIGIN);

        assertTrue(topics.contains(MemoryAssociationTrigger.TOPIC_REMEMBER_COMBAT));
        assertTrue(system.getPlayerFeedbackAdjustment("gather_wood") > 0.0F);
    }
}
