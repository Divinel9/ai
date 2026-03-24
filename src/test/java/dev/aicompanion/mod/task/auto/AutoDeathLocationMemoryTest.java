package dev.aicompanion.mod.task.auto;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class AutoDeathLocationMemoryTest {
    @Test
    void testDeathRecorded() {
        AutoDeathLocationMemory memory = new AutoDeathLocationMemory();

        memory.recordDeath(new BlockPos(3, 20, 4), "fall", 200L);

        assertEquals(1, memory.getDeathLocations().size());
        assertEquals("fall", memory.getDeathLocations().getFirst().cause());
    }
}
