package dev.aicompanion.mod.observation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class ObservationThreatAlertTest {
    @Test
    void fiveHostilesTriggersAlert() {
        assertEquals("observe:threat_alert:5", ObservationReportHandler.checkThreatAlert(5));
    }

    @Test
    void tenHostilesAlertContainsCount() {
        String alert = ObservationReportHandler.checkThreatAlert(10);

        assertTrue(alert.contains("10"));
    }

    @Test
    void fourHostilesNoAlert() {
        assertEquals("", ObservationReportHandler.checkThreatAlert(4));
    }

    @Test
    void zeroHostilesNoAlert() {
        assertEquals("", ObservationReportHandler.checkThreatAlert(0));
    }

    @Test
    void negativeHostilesNoAlert() {
        assertEquals("", ObservationReportHandler.checkThreatAlert(-1));
    }

    @Test
    void alertCodeFormat() {
        String alert = ObservationReportHandler.checkThreatAlert(7);

        assertTrue(alert.startsWith("observe:threat_alert:"));
        assertFalse(alert.isEmpty());
    }
}
