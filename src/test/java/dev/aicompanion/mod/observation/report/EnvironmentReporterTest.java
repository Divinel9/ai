package dev.aicompanion.mod.observation.report;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class EnvironmentReporterTest {
    private final EnvironmentReporter reporter = new EnvironmentReporter();

    @Test
    void reportContainsAllEnvironmentParts() {
        assertEquals("observation:environment:weather=rain:time=day:biome=plains", reporter.report("rain", 6000L, "plains"));
    }

    @Test
    void timePhaseResolvesDay() {
        assertEquals("day", reporter.getTimePhase(6000L));
    }

    @Test
    void changedValuesAreDetected() {
        assertTrue(reporter.hasChanged("clear", "rain"));
    }
}
