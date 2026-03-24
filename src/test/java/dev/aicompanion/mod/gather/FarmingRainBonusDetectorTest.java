package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class FarmingRainBonusDetectorTest {
    @Test
    void testDetectRainBonus() {
        FarmingRainBonusDetector detector = new FarmingRainBonusDetector();

        assertEquals(1.25D, detector.detectRainBonus(true, true));
        assertEquals(1.0D, detector.detectRainBonus(true, false));
        assertEquals("farm:rain_bonus:multiplier=1.25", detector.emitCode(1.25D));
    }
}
