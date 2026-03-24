package dev.aicompanion.mod.memory;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class PoiConfidenceTest {

    @Test
    void fiveSightingsHasFullConfidence() {
        MemorySystem memorySystem = new MemorySystem();
        PointOfInterestMemory poi = new PointOfInterestMemory("cave", "test", BlockPos.ORIGIN, 0L, 100L, 5);

        assertEquals(1.0f, memorySystem.getPoiConfidence(poi, 100L));
    }

    @Test
    void oneSightingStartsAtPointThreeConfidence() {
        MemorySystem memorySystem = new MemorySystem();
        PointOfInterestMemory poi = new PointOfInterestMemory("cave", "test", BlockPos.ORIGIN, 0L, 100L, 1);

        assertEquals(0.2f, memorySystem.getPoiConfidence(poi, 100L));
    }

    @Test
    void threeSightingsReachPointSixConfidence() {
        MemorySystem memorySystem = new MemorySystem();
        PointOfInterestMemory poi = new PointOfInterestMemory("cave", "test", BlockPos.ORIGIN, 0L, 100L, 3);

        assertEquals(0.6f, memorySystem.getPoiConfidence(poi, 100L));
    }

    @Test
    void confidenceDecaysOverTime() {
        MemorySystem memorySystem = new MemorySystem();
        PointOfInterestMemory poi = new PointOfInterestMemory("cave", "test", BlockPos.ORIGIN, 0L, 100L, 3);

        assertEquals(0.4f, memorySystem.getPoiConfidence(poi, 100L + MemorySystem.CONFIDENCE_DECAY_INTERVAL_TICKS * 2));
    }
}
