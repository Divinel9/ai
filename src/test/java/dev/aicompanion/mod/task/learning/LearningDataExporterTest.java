package dev.aicompanion.mod.task.learning;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.Test;

final class LearningDataExporterTest {
    @Test
    void exporterEscapesJsonAndTracksBudget() {
        LearningDataExporter exporter = new LearningDataExporter();
        TaskSuccessTracker tracker = new TaskSuccessTracker();
        tracker.recordResult("mine_iron", true);

        String json = exporter.exportJson(tracker, new LearningReporter());
        assertTrue(json.startsWith("{\"status\":\"learning:report:tracked_types="));
        assertEquals(Map.of("public", 1), exporter.exportData(Map.of("public", 1, "secret_token", 2)));
        assertTrue(exporter.withinResourceBudget(3, 1000.0D));
    }
}
