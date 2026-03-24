package dev.aicompanion.mod.memory;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class MemoryTimeClassifierTest {

    @Test
    void testTimeClassification() {
        MemoryTimeClassifier classifier = new MemoryTimeClassifier();
        MemoryEvent justNow = new MemoryEvent(MemoryEventType.OBSERVATION, "a", 1, 100L, BlockPos.ORIGIN);
        MemoryEvent old = new MemoryEvent(MemoryEventType.OBSERVATION, "b", 1, 0L, BlockPos.ORIGIN);

        assertEquals("time.just_now", classifier.classifyByTime(justNow, 200L));
        assertEquals("time.recent", classifier.classifyByTime(old, 20000L));
        assertEquals("time.very_old", classifier.classifyByTime(old, 200000L));
    }
}
