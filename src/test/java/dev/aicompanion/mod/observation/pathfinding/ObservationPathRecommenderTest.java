package dev.aicompanion.mod.observation.pathfinding;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class ObservationPathRecommenderTest {
    private final ObservationPathRecommender recommender = new ObservationPathRecommender();

    @Test
    void noThreatsUsesStraightPath() {
        List<BlockPos> path = recommender.recommend(new BlockPos(0, 64, 0), new BlockPos(2, 64, 0), List.of());
        assertEquals(List.of(new BlockPos(0, 64, 0), new BlockPos(1, 64, 0), new BlockPos(2, 64, 0)), path);
    }

    @Test
    void threatInMiddleCreatesDetour() {
        List<BlockPos> path = recommender.recommend(new BlockPos(0, 64, 0), new BlockPos(2, 64, 0), List.of(new BlockPos(1, 64, 0)));
        assertTrue(path.stream().noneMatch(pos -> pos.equals(new BlockPos(1, 64, 0))));
    }

    @Test
    void directSafetyCheckUsesAvoidanceDistance() {
        assertTrue(recommender.isPathSafe(new BlockPos(0, 64, 0), List.of(new BlockPos(10, 64, 0))));
    }

    @Test
    void recommendationProducesSafeScoreStatus() {
        ObservationPathRecommender.PathRecommendation recommendation = recommender.recommendSafePath(
            new BlockPos(0, 64, 0),
            new BlockPos(2, 64, 0),
            List.of(new BlockPos(1, 64, 0)),
            List.of()
        );
        assertTrue(recommender.emitRecommendationCode(recommendation).startsWith("observation:path_recommended:safe_score="));
    }
}
