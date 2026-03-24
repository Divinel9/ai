package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class DarknessDetectorTest {

    @Test
    void veryDarkAreaReportsTooDark() {
        assertEquals("env:light:too_dark", DarknessDetector.checkLightLevel(2).orElseThrow());
    }

    @Test
    void moderateDarknessReportsMobSpawnRisk() {
        assertEquals("env:light:mob_spawn_risk", DarknessDetector.checkLightLevel(5).orElseThrow());
    }

    @Test
    void brightAreaHasNoWarning() {
        assertTrue(DarknessDetector.checkLightLevel(12).isEmpty());
    }

    @Test
    void darknessHandlingDifferentiatesTorchAndCaution() {
        assertEquals("env.darkness_alert:torch_interval=6", DarknessDetector.handleDarkness(3, true));
        assertEquals("env.darkness_alert:caution", DarknessDetector.handleDarkness(3, false));
        assertEquals("env.darkness_alert:clear", DarknessDetector.handleDarkness(10, true));
    }
}
