package dev.aicompanion.mod.observation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class ObservationDetectionPhase39Test {
    @Test
    void detectsNightFallAndDawnTransitions() {
        ObservationReportHandler handler = new ObservationReportHandler();

        assertTrue(handler.detectDayNightTransition(12000L).isEmpty());
        assertEquals("observation:time_change:to=night", handler.detectDayNightTransition(13500L).orElseThrow());
        assertEquals("observation:time_change:to=day", handler.detectDayNightTransition(100L).orElseThrow());
    }

    @Test
    void ignoresStableDayNightState() {
        ObservationReportHandler handler = new ObservationReportHandler();

        assertTrue(handler.detectDayNightTransition(6000L).isEmpty());
    }

    @Test
    void detectsWeatherTransitionsOnlyOnChange() {
        ObservationReportHandler handler = new ObservationReportHandler();

        assertTrue(handler.detectWeatherChange(false).isEmpty());
        assertEquals("observation:weather_change:from=clear:to=rain", handler.detectWeatherChange(true).orElseThrow());
        assertTrue(handler.detectWeatherChange(true).isEmpty());
        assertEquals("observation:weather_change:from=rain:to=clear", handler.detectWeatherChange(false).orElseThrow());
    }
}
