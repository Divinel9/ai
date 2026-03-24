package dev.aicompanion.mod.memory;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class PoiExpirationTest {

    @Test
    void expiresSingleSightingPoisAfterThirtyMinutes() {
        MemorySystem memorySystem = new MemorySystem();
        BlockPos pos = new BlockPos(1, 64, 1);
        memorySystem.rememberPointOfInterest("cave", "cave-a", pos, 0L);

        int removed = memorySystem.expireOldPois(36001L);

        assertEquals(1, removed);
        assertEquals(0, memorySystem.snapshotPointsOfInterest().size());
    }

    @Test
    void keepsRepeatedPoisEvenWhenOld() {
        MemorySystem memorySystem = new MemorySystem();
        BlockPos pos = new BlockPos(2, 64, 2);
        memorySystem.rememberPointOfInterest("cave", "cave-a", pos, 0L);
        memorySystem.rememberPointOfInterest("cave", "cave-a", pos, 10L);

        int removed = memorySystem.expireOldPois(36020L);

        assertEquals(0, removed);
        assertEquals(1, memorySystem.snapshotPointsOfInterest().size());
    }

    @Test
    void keepsShelterPoisFromExpiring() {
        MemorySystem memorySystem = new MemorySystem();
        BlockPos pos = new BlockPos(3, 64, 3);
        memorySystem.rememberPointOfInterest("shelter", "house", pos, 0L);

        int removed = memorySystem.expireOldPois(36020L);

        assertEquals(0, removed);
        assertEquals(1, memorySystem.snapshotPointsOfInterest().size());
    }
}
