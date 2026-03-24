package dev.aicompanion.mod.observation.hazard;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class ObservationHazardMasterplanTest {
    @Test
    void riskMapTracksHighRiskZones() {
        EnvironmentRiskMap riskMap = new EnvironmentRiskMap();
        BlockPos lava = new BlockPos(1, 64, 1);
        riskMap.putRisk(lava, EnvironmentRiskMap.LAVA_RISK);

        assertEquals(EnvironmentRiskMap.LAVA_RISK, riskMap.getRiskScore(lava));
        assertEquals(List.of(lava), riskMap.getHighRiskZones(BlockPos.ORIGIN, 5));
        EnvironmentRiskMap.RiskSummary summary = riskMap.summarizeAround(BlockPos.ORIGIN, 5);
        assertEquals(1, summary.entries());
        assertEquals(1, summary.highRiskCount());
        assertEquals(EnvironmentRiskMap.LAVA_RISK, summary.highestRisk());
    }

    @Test
    void safePathFinderDetoursAroundHighRisk() {
        EnvironmentRiskMap riskMap = new EnvironmentRiskMap();
        riskMap.putRisk(new BlockPos(1, 64, 0), EnvironmentRiskMap.LAVA_RISK);
        SafePathFinder pathFinder = new SafePathFinder();

        List<BlockPos> path = pathFinder.findSafePath(new BlockPos(0, 64, 0), new BlockPos(2, 64, 0), riskMap);
        assertFalse(path.contains(new BlockPos(1, 64, 0)));
        assertEquals(new BlockPos(2, 64, 0), path.getLast());
        assertTrue(pathFinder.scorePath(path, riskMap, new BlockPos(2, 64, 0)) > 70.0D);
    }

    @Test
    void safeZoneDetectorRequiresZeroRiskCenter() {
        EnvironmentRiskMap riskMap = new EnvironmentRiskMap();
        SafeZoneDetector detector = new SafeZoneDetector();
        assertEquals("observation:safe_zone:pos=0,64,0:size=9:score=100:risk=0", detector.detect(new BlockPos(0, 64, 0), riskMap).orElseThrow());

        riskMap.putRisk(new BlockPos(0, 64, 0), EnvironmentRiskMap.FIRE_RISK);
        assertTrue(detector.detect(new BlockPos(0, 64, 0), riskMap).isEmpty());
    }

    @Test
    void safeZoneScoreDropsWhenNearbyRiskAccumulates() {
        EnvironmentRiskMap riskMap = new EnvironmentRiskMap();
        SafeZoneDetector detector = new SafeZoneDetector();
        riskMap.putRisk(new BlockPos(1, 64, 0), 20);
        riskMap.putRisk(new BlockPos(1, 64, 1), 20);

        assertEquals("observation:safe_zone:pos=0,64,0:size=9:score=96:risk=4", detector.detect(new BlockPos(0, 64, 0), riskMap).orElseThrow());
    }
}
