package dev.aicompanion.mod.observation.threat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class HostilePatrolAnalyzerTest {
    @Test
    void testSkeletonPatrolDetected() {
        UUID hostileId = UUID.randomUUID();
        List<HostilePatrolAnalyzer.PatrolRoute> routes = HostilePatrolAnalyzer.analyzePatrolSamples(
            Map.of(hostileId, List.of(
                new BlockPos(0, 64, 0),
                new BlockPos(4, 64, 0),
                new BlockPos(4, 64, 4),
                new BlockPos(1, 64, 1))),
            HostilePatrolAnalyzer.PATROL_OBSERVATION_TICKS);

        assertEquals(1, routes.size());
        assertTrue(routes.getFirst().looping());
    }

    @Test
    void loopingInterceptRouteRaisesPatrolRisk() {
        UUID hostileId = UUID.randomUUID();
        List<HostilePatrolAnalyzer.PatrolRoute> routes = HostilePatrolAnalyzer.analyzePatrolSamples(
            Map.of(hostileId, List.of(
                new BlockPos(0, 64, 0),
                new BlockPos(2, 64, 0),
                new BlockPos(2, 64, 2),
                new BlockPos(0, 64, 1))),
            HostilePatrolAnalyzer.PATROL_OBSERVATION_TICKS);

        int risk = new HostilePatrolAnalyzer().patrolRiskScore(routes, new BlockPos(1, 64, 1));
        assertTrue(risk > 40);
    }
}
