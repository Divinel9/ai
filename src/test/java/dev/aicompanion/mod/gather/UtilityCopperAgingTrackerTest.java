package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class UtilityCopperAgingTrackerTest {
    @Test
    void testTrackAgingStage() {
        UtilityCopperAgingTracker tracker = new UtilityCopperAgingTracker();
        assertEquals("utility:copper:stage=2:pos=1,64,1", tracker.trackAgingStage(new BlockPos(1, 64, 1), 0L, 48000L));
    }
}
