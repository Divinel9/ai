package dev.aicompanion.mod.memory;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class MemoryDecayManagerTest {

    @Test
    void testTimeDecay() {
        MemoryDecayManager manager = new MemoryDecayManager();
        MemoryEvent event = new MemoryEvent(MemoryEventType.OBSERVATION, "routine gather", 1, 0L, BlockPos.ORIGIN);

        Map<String, Float> decay = manager.applyTimeDecay(List.of(event), MemoryDecayManager.DECAY_HALF_LIFE_TICKS);

        assertTrue(decay.values().iterator().next() < 0.5F);
    }

    @Test
    void testDecayExemption() {
        MemoryDecayManager manager = new MemoryDecayManager();
        MemoryEvent event = new MemoryEvent(MemoryEventType.HAZARD, "boss milestone discovered", 5, 0L, BlockPos.ORIGIN);

        assertTrue(manager.isDecayExempt(event));
        assertFalse(manager.isDecayExempt(new MemoryEvent(MemoryEventType.OBSERVATION, "routine sort", 1, 0L, BlockPos.ORIGIN)));
    }
}
