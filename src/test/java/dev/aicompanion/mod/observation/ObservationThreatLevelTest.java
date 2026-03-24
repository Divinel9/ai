package dev.aicompanion.mod.observation;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class ObservationThreatLevelTest {
    @Test
    void zeroHostilesIsNormal() {
        assertEquals("[정상]", ObservationReportHandler.classifyThreatLevel(0));
    }

    @Test
    void oneOrTwoIsCaution() {
        assertEquals("[주의]", ObservationReportHandler.classifyThreatLevel(1));
        assertEquals("[주의]", ObservationReportHandler.classifyThreatLevel(2));
    }

    @Test
    void threeToFiveIsDanger() {
        assertEquals("[위험]", ObservationReportHandler.classifyThreatLevel(3));
        assertEquals("[위험]", ObservationReportHandler.classifyThreatLevel(5));
    }

    @Test
    void sixPlusIsCritical() {
        assertEquals("[긴박]", ObservationReportHandler.classifyThreatLevel(6));
        assertEquals("[긴박]", ObservationReportHandler.classifyThreatLevel(100));
    }
}
