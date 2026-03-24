package dev.aicompanion.mod.observation.scanner;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class DepthEstimatorTest {
    @Test
    void testDeepslateDepth() {
        DepthEstimator.DepthInfo info = DepthEstimator.estimateDepth(-8, 63);
        assertEquals("deepslate", info.band());
        assertTrue(info.belowSeaLevel());
    }
}
