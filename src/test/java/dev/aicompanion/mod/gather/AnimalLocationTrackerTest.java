package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class AnimalLocationTrackerTest {
    @Test
    void testUpdateAndGetLocation() {
        AnimalLocationTracker tracker = new AnimalLocationTracker();

        tracker.updateLocation("sheep-2", new BlockPos(4, 64, 9), 200L);

        assertEquals(new BlockPos(4, 64, 9), tracker.getLastKnownLocation("sheep-2"));
    }
}
