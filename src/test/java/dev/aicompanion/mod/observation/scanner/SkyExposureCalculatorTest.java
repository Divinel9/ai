package dev.aicompanion.mod.observation.scanner;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class SkyExposureCalculatorTest {
    @Test
    void testCaveHasZeroExposure() {
        float exposure = SkyExposureCalculator.calculateExposureFromColumns(0, 9);
        assertEquals(0.0F, exposure);
        assertTrue(SkyExposureCalculator.isCovered(exposure));
    }
}
