package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class TradeTaskControllerFarmingCycleTest {
    @Test
    void queuesFarmCycleWhenWheatTradeMaterialIsMissing() {
        assertTrue(TradeTaskController.shouldQueueFarmForTrade("wheat", 0, 20));
        assertEquals("HARVEST_RIPE_CROPS", TradeTaskController.farmingTaskActionIdForTrade(true));
        assertEquals("trade:farm_queue:wheat", TradeTaskController.farmingTradeQueueMessage("wheat"));
    }

    @Test
    void keepsOriginalShortageFlowForNonCropMaterials() {
        assertFalse(TradeTaskController.shouldQueueFarmForTrade("emerald", 0, 1));
        assertFalse(TradeTaskController.isFarmableTradeMaterial("emerald"));
    }

    @Test
    void skipsFarmQueueWhenMaterialIsAlreadyAffordable() {
        assertFalse(TradeTaskController.shouldQueueFarmForTrade("carrot", 16, 12));
        assertEquals(0, TradeTaskController.tradeMaterialShortage(16, 12));
    }
}
