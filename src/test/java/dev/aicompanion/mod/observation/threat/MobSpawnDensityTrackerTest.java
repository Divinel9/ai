package dev.aicompanion.mod.observation.threat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import org.junit.jupiter.api.Test;

final class MobSpawnDensityTrackerTest {
    @Test
    void testHighDensityChunkDetected() {
        MobSpawnDensityTracker tracker = new MobSpawnDensityTracker();
        var density = MobSpawnDensityTracker.trackDensityFromPositions(List.of(
            new BlockPos(8, 64, 8),
            new BlockPos(9, 64, 9),
            new BlockPos(24, 64, 24)
        ));
        assertEquals(2, density.get(new ChunkPos(new BlockPos(8, 64, 8))));
        assertEquals(0, tracker.hotspotCount(density));
        assertTrue(tracker.averageDensity(density) >= 1.0D);
    }
}
