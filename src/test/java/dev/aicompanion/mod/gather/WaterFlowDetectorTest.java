package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class WaterFlowDetectorTest {

    @Test
    void stillWaterIsNotFlowing() {
        assertTrue(!WaterFlowDetector.isFlowing(WaterFlowDetector.FlowDirection.STILL));
    }

    @Test
    void flowDirectionEnumHasSixValues() {
        assertEquals(6, WaterFlowDetector.FlowDirection.values().length);
    }

    @Test
    void movingDirectionCountsAsFlowing() {
        assertTrue(WaterFlowDetector.isFlowing(WaterFlowDetector.FlowDirection.NORTH));
    }
}
