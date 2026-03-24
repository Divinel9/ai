package dev.aicompanion.mod.task.quality;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

final class QualityAlertSystemTest {
    @Test
    void testLowScoreAlert() {
        List<QualityAlert> alerts = new QualityAlertSystem().checkAlerts(
            Map.of("combat", 0.35f, "build", 0.82f),
            Map.of("combat", 0.65f, "build", 0.70f)
        );

        assertEquals(1, alerts.size());
        assertEquals("combat", alerts.get(0).metricName());
        assertTrue(alerts.get(0).statusCode().startsWith("quality:alert:metric=combat"));
    }
}
