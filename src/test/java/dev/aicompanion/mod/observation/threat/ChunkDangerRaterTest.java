package dev.aicompanion.mod.observation.threat;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import net.minecraft.util.math.ChunkPos;
import org.junit.jupiter.api.Test;

final class ChunkDangerRaterTest {
    @Test
    void testDeepDarkChunkHighRating() {
        int rating = ChunkDangerRater.rateChunkDanger(4, 2, 6, -20);
        assertTrue(rating >= ChunkDangerRater.CHUNK_DANGER_HIGH);
    }

    @Test
    void regionalDangerCombinesChunkDensityPatrolAndRaid() {
        ChunkDangerRater rater = new ChunkDangerRater();
        int rating = rater.rateRegionalDanger(Map.of(new ChunkPos(0, 0), 4, new ChunkPos(1, 0), 3), 65, 55, 80);
        assertTrue(rating > ChunkDangerRater.CHUNK_DANGER_HIGH);
    }
}
