package dev.aicompanion.mod.observation.history;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

final class ObservationHistoryAnalyzerTest {
    private final ObservationHistoryAnalyzer analyzer = new ObservationHistoryAnalyzer();

    @Test
    void repeatedObservationBecomesPattern() {
        assertEquals(Map.of("zombie", 4), analyzer.findPattern(List.of("zombie", "zombie", "zombie", "zombie")));
    }

    @Test
    void belowThresholdDoesNotBecomePattern() {
        assertTrue(analyzer.findPattern(List.of("zombie", "zombie")).isEmpty());
    }

    @Test
    void multiplePatternsAreReturned() {
        Map<String, Integer> patterns = analyzer.findPattern(List.of("zombie", "zombie", "zombie", "skeleton", "skeleton", "skeleton"));
        assertEquals(2, patterns.size());
    }

    @Test
    void observationRecordsProduceConfidencePatternCode() {
        List<ObservationHistoryAnalyzer.ObservationRecord> history = java.util.List.of(
            new ObservationHistoryAnalyzer.ObservationRecord("hostile_spawn", 13000L),
            new ObservationHistoryAnalyzer.ObservationRecord("hostile_spawn", 13100L),
            new ObservationHistoryAnalyzer.ObservationRecord("hostile_spawn", 13200L),
            new ObservationHistoryAnalyzer.ObservationRecord("hostile_spawn", 13300L),
            new ObservationHistoryAnalyzer.ObservationRecord("hostile_spawn", 13400L),
            new ObservationHistoryAnalyzer.ObservationRecord("hostile_spawn", 13500L),
            new ObservationHistoryAnalyzer.ObservationRecord("hostile_spawn", 13600L),
            new ObservationHistoryAnalyzer.ObservationRecord("hostile_spawn", 13700L)
        );
        assertTrue(analyzer.detectPattern(history).orElseThrow().startsWith("observation:pattern_detected:type=hostile_spawn@hour=13:confidence="));
    }
}
