package dev.aicompanion.mod.memory.tagging;

import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.memory.MemoryEvent;
import dev.aicompanion.mod.memory.MemoryEventType;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class MemoryTaggerTest {
    @Test
    void infersCombatAndDangerTags() {
        MemoryEvent event = new MemoryEvent(MemoryEventType.HAZARD, "combat:hostile:danger", 3, 10L, BlockPos.ORIGIN);

        assertTrue(MemoryTagger.inferTags(event).contains("combat"));
        assertTrue(MemoryTagger.inferTags(event).contains("danger"));
    }
}
