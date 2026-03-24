package dev.aicompanion.mod.observation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

final class ObservationReportHandlerPhase13Test {
    @Test
    void addsWarningTagWhenFiveOrMoreHostiles() {
        assertEquals("[위험] ", ObservationReportHandler.formatThreatLevelTag(5));
    }

    @Test
    void addsAttentionTagForThreeOrFourHostiles() {
        assertEquals("[주의] ", ObservationReportHandler.formatThreatLevelTag(3));
        assertEquals("[주의] ", ObservationReportHandler.formatThreatLevelTag(4));
    }

    @Test
    void noThreatTagForTwoOrFewerHostiles() {
        assertEquals("", ObservationReportHandler.formatThreatLevelTag(2));
        assertEquals("", ObservationReportHandler.formatThreatLevelTag(0));
    }

    @Test
    void entityBreakdownSeparatesHostileFromPassive() {
        String report = ObservationReportHandler.formatEntityBreakdown(
            List.of("zombie", "zombie", "cow", "skeleton")
        );

        assertTrue(report.contains("hostile:3"), report);
        assertTrue(report.contains("passive:1"), report);
        assertTrue(report.contains("소x1"), report);
    }
}
