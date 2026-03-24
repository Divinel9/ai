package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class TradeTaskControllerFarmCycleTest {
    @Test
    void tradeOutcomeKindDistinguishesResults() {
        assertEquals("trade_completed", TradeTaskController.tradeOutcomeKind(true, "traded 5 wheat for 1 emerald"));
        assertEquals("merchant_not_found", TradeTaskController.tradeOutcomeKind(false, "no matching nearby merchant was found"));
        assertEquals("trade_material_missing", TradeTaskController.tradeOutcomeKind(false, "trade materials did not match"));
        assertEquals("trade_failed", TradeTaskController.tradeOutcomeKind(false, "unknown reason"));
    }

    @Test
    void stockThresholdDeterminesNeedForFarming() {
        assertTrue(TradeTaskController.needsMoreCropForTradeForTest("wheat", 5, 10));
        assertFalse(TradeTaskController.needsMoreCropForTradeForTest("wheat", 10, 10));
        assertFalse(TradeTaskController.needsMoreCropForTradeForTest("wheat", 15, 10));
        assertEquals("HARVEST_RIPE_CROPS", TradeTaskController.farmingTaskActionIdForTrade(true));
    }
}
