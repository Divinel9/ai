package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class AnimalHoneyTrackerTest {
    @Test
    void testTrackHoneyLevel() {
        AnimalHoneyTracker tracker = new AnimalHoneyTracker();
        BlockPos hive = new BlockPos(3, 64, 3);

        int level = tracker.trackHoneyLevel(hive, 5);

        assertEquals(5, level);
        assertTrue(tracker.isReadyForHarvest(hive));
    }
}
