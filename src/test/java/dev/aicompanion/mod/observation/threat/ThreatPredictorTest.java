package dev.aicompanion.mod.observation.threat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class ThreatPredictorTest {
    private final ThreatPredictor predictor = new ThreatPredictor();

    @Test
    void darkNightIsDanger() {
        assertEquals(ThreatPredictor.ThreatForecast.DANGER, predictor.predictThreat(15000L, 3));
    }

    @Test
    void brightDayIsSafe() {
        assertEquals(ThreatPredictor.ThreatForecast.SAFE, predictor.predictThreat(6000L, 15));
    }

    @Test
    void nightBoundaryCountsAsNight() {
        assertTrue(predictor.isNight(13000L));
    }

    @Test
    void detailedThreatIncludesReasonAndStatusCode() {
        ThreatPredictor.ThreatAssessment assessment = predictor.predictThreatDetailed(15000L, 3);
        assertEquals(ThreatPredictor.ThreatForecast.DANGER, assessment.forecast());
        assertEquals("night_low_light", assessment.reason());
        assertEquals("observation:threat_prediction:level=danger:reason=night_low_light:severity=70", predictor.emitThreatCode(15000L, 3));
    }

    @Test
    void raidDensityAndPatrolEscalateForecast() {
        ThreatPredictor.ThreatAssessment assessment = predictor.predictThreatDetailed(15000L, 8, 4, 2, 72, 60, true, true, true);
        assertEquals(ThreatPredictor.ThreatForecast.DANGER, assessment.forecast());
        assertEquals("raid_omen", assessment.reason());
        assertTrue(assessment.severity() >= ThreatPredictor.DANGER_SCORE_THRESHOLD);
    }

    @Test
    void wardenSpawnerPhantomAndTerrainFeedSharedForecastSurface() {
        ThreatPredictor.ThreatAssessment assessment = predictor.predictThreatDetailed(6000L, 10, 0, 0, 0, 0, false, false, false, 82, 60, 70, 65);
        assertEquals(ThreatPredictor.ThreatForecast.DANGER, assessment.forecast());
        assertEquals("warden_imminent", assessment.reason());
        assertTrue(assessment.severity() >= ThreatPredictor.DANGER_SCORE_THRESHOLD);
    }
}
