package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class FarmingYieldPredictorTest {
    @Test
    void testPredictYield() {
        FarmingYieldPredictor predictor = new FarmingYieldPredictor();

        assertEquals(36, predictor.predictYield("wheat", 20, 1.0D));
        assertEquals(20, predictor.predictYield("beetroot", 12, 1.4D));
    }
}
