package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

final class TradeTaskControllerPhase44Test {
    @Test
    void bestTradePlanChoosesHighestPositiveProfit() {
        List<TradeTaskController.MarketTradeOffer> offers = List.of(
            new TradeTaskController.MarketTradeOffer("wheat", 3, 4, "farmer_a"),
            new TradeTaskController.MarketTradeOffer("wheat", 5, 8, "farmer_b"),
            new TradeTaskController.MarketTradeOffer("bread", 5, 5, "farmer_c")
        );

        TradeTaskController.TradePlan plan = TradeTaskController.findBestTrade(offers).orElseThrow();
        assertEquals("wheat", plan.buy().item());
        assertEquals(4, plan.profit());
        assertFalse(TradeTaskController.findBestTrade(List.of(
            new TradeTaskController.MarketTradeOffer("bread", 5, 5, "a"),
            new TradeTaskController.MarketTradeOffer("bread", 5, 5, "b")
        )).isPresent());
    }

    @Test
    void ledgerGoalAndReportHelpersStayStable() {
        List<TradeTaskController.LedgerEntry> entries = List.of(
            new TradeTaskController.LedgerEntry(10, "trade", 1000L, true),
            new TradeTaskController.LedgerEntry(3, "repair", 2000L, false),
            new TradeTaskController.LedgerEntry(4, "trade", 23000L, true)
        );

        assertEquals(11, TradeTaskController.getBalance(entries));
        assertEquals(14, TradeTaskController.getDailyIncome(entries, 24000L));
        assertEquals("POOR", TradeTaskController.economyGrade(5));
        assertEquals("STABLE", TradeTaskController.economyGrade(10));
        assertEquals("trade:goal:enchanted_book:progress=11/30", TradeTaskController.activeTradeGoalStatus("enchanted_book", 30, 11));
        assertEquals("trade:goal:complete:enchanted_book", TradeTaskController.activeTradeGoalStatus("enchanted_book", 10, 12));
        assertTrue(TradeTaskController.generateReport(Long.MIN_VALUE, 11, 14, 3, 24000L).isPresent());
        assertFalse(TradeTaskController.generateReport(22000L, 11, 14, 3, 24000L).isPresent());
    }

    @Test
    void failureCostFormatsWithTwoDecimals() {
        assertEquals(5.0D, TradeTaskController.calculateFailureCost(200, 3));
        assertEquals("trade:failure_cost:total=5.00", TradeTaskController.failureCostStatusCode(5.0D));
    }
}
