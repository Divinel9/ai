package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class TradeRestockPredictorTest {
    @Test
    void testPredictRestock() {
        TradeRestockPredictor predictor = new TradeRestockPredictor();

        assertEquals(23000L, predictor.predictRestock("merchant_a", 1000L, 2000L));
    }
}
