package dev.aicompanion.mod.observation;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class ObservationLearningPhase43Test {
    @Test
    void classifyEnvironmentUsesAltitudeFallback() {
        assertEquals("surface", ObservationReportHandler.classifyEnvironment(null));
    }
}
