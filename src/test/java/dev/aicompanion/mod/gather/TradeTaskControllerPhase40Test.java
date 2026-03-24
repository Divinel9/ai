package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.Set;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class TradeTaskControllerPhase40Test {
    @Test
    void priceStockProfitAndBatchHelpersWorkTogether() {
        assertTrue(TradeTaskController.isBetterPrice(5, 10));
        assertFalse(TradeTaskController.isBetterPrice(15, 10));
        assertEquals("trade_price_diamond_sword", TradeTaskController.tradePriceOutcomeKey("diamond_sword"));
        assertTrue(TradeTaskController.isStockAvailable(false));
        assertEquals("trade:stock_depleted:farmer:wheat", TradeTaskController.stockDepletedStatusCode("farmer", "wheat"));
        assertEquals("100_64_200", TradeTaskController.merchantCacheKey(new BlockPos(100, 64, 200)));
        assertEquals(150.0D, TradeTaskController.tradeProfitRate(10, 25));
        assertEquals(-50.0D, TradeTaskController.tradeProfitRate(10, 5));
        assertEquals(8, TradeTaskController.computeBatchTradeCount(64, 8, 12));
        assertEquals(5, TradeTaskController.computeBatchTradeCount(64, 8, 5));
        assertTrue(TradeTaskController.shouldBatchTrade(16, 8));
    }

    @Test
    void failurePoiEmeraldAndPriorityHelpersStayStable() {
        assertEquals("wrong_item", TradeTaskController.tradeFailureDetailCode(false, true, false, false));
        assertEquals("trade:failed:no_stock", TradeTaskController.detailedTradeFailureStatusCode("no_stock"));
        assertTrue(TradeTaskController.hasMerchantMoved(new BlockPos(0, 64, 0), new BlockPos(10, 64, 0), 5));
        assertEquals("merchant", TradeTaskController.merchantPoiKind());
        assertEquals("farmer_merchant", TradeTaskController.merchantPoiLabel("farmer"));
        assertEquals(1900L, TradeTaskController.estimateRestockEta(1000L, 1500L, 2400L));
        assertEquals("trade:restock_eta:100_64_200:600", TradeTaskController.restockEtaStatusCode("100_64_200", 600L));
        assertEquals(12, TradeTaskController.computeEmeraldDeficit(20, 8));
        assertEquals("trade:emerald_plan:diamond_sword:need=20:have=8", TradeTaskController.emeraldPlanStatusCode("diamond_sword", 20, 8));
        assertFalse(TradeTaskController.canAffordTrade(20, 8));
        assertEquals("emerald", TradeTaskController.mostRequestedItem(Map.of("wheat", 3, "emerald", 7, "diamond", 2)));
        assertEquals(4, TradeTaskController.incrementRequestCount(Map.of("wheat", 3), "wheat").get("wheat"));
        assertEquals("trade:priority:emerald:5", TradeTaskController.tradeItemPriorityStatusCode("emerald", 5));
    }

    @Test
    void merchantScanCleanupRareStatsAndTrustHelpersHold() {
        assertTrue(TradeTaskController.isNewMerchant(new BlockPos(1, 64, 1), Set.of()));
        assertFalse(TradeTaskController.isNewMerchant(new BlockPos(1, 64, 1), Set.of(new BlockPos(1, 64, 1))));
        assertEquals("wheat,emerald,book", TradeTaskController.offerScanSummary(java.util.List.of("wheat", "emerald", "book")));
        assertEquals("trade:new_merchant:farmer:4", TradeTaskController.newMerchantStatusCode("farmer", 4));
        assertTrue(TradeTaskController.isTradeJunkItem("glass_bottle", TradeTaskController.TRADE_JUNK_ITEMS));
        assertEquals(5, TradeTaskController.countJunkItems(Map.of("glass_bottle", 3, "diamond", 1, "bowl", 2), TradeTaskController.TRADE_JUNK_ITEMS));
        assertTrue(TradeTaskController.isRareTradeOffer("enchanted_book", TradeTaskController.RARE_TRADE_PREFIXES));
        assertEquals("trade:rare_offer:enchanted_book", TradeTaskController.rareOfferStatusCode("enchanted_book"));
        assertEquals("trade:stats:total=15:net_emeralds=42", TradeTaskController.tradeStatsStatusCode(15, 42));
        assertEquals(25, TradeTaskController.updateNetEmeralds(30, -5));
        assertTrue(TradeTaskController.isEmeraldGoalReached(64, 64));
        assertEquals("trade:goal:emerald:64:42", TradeTaskController.emeraldGoalStatusCode(64, 42));
        assertEquals(70, TradeTaskController.computeTrustPercent(7, 3));
        assertTrue(TradeTaskController.shouldExcludeMerchant(25, 70));
        assertEquals("trade:trust:100_64_200:30", TradeTaskController.merchantTrustStatusCode("100_64_200", 30));
    }
}
