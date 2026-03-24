package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

final class TradePhase48Test {
    @Test
    void marketTrendRiskAndStrategyHelpersStayStable() {
        MarketAnalyzer analyzer = new MarketAnalyzer();
        TradeRiskManager riskManager = new TradeRiskManager();
        TradeStrategySelector selector = new TradeStrategySelector();

        assertEquals(MarketAnalyzer.Trend.RISING, analyzer.analyzeTrend("wheat", List.of(
            new MarketAnalyzer.PricePoint(10, 0L),
            new MarketAnalyzer.PricePoint(12, 10L)
        )));
        assertEquals(MarketAnalyzer.Trend.STABLE, analyzer.analyzeTrend("wheat", List.of(
            new MarketAnalyzer.PricePoint(10, 0L),
            new MarketAnalyzer.PricePoint(10, 10L)
        )));
        assertEquals(TradeRiskManager.RiskLevel.HIGH, riskManager.assessRisk(35, 100));
        assertFalse(riskManager.shouldProceed(TradeRiskManager.RiskLevel.HIGH));
        assertEquals("aggressive", selector.selectStrategy(MarketAnalyzer.Trend.RISING, 0.2D, 50));
        assertEquals("conservative", selector.selectStrategy(MarketAnalyzer.Trend.FALLING, 0.1D, 50));
        assertEquals("minimal", selector.selectStrategy(MarketAnalyzer.Trend.RISING, 0.1D, 5));
    }

    @Test
    void automationLoopAndControllerAutomationStatusAdvance() {
        TradeAutomationLoop loopHelper = new TradeAutomationLoop();
        TradeAutomationLoop.TradeLoop loop = loopHelper.createLoop("wheat", "emerald", "farmer_1");

        assertEquals(0, loop.cycleCount());
        assertTrue(loopHelper.canContinue(loop));
        loop = loopHelper.incrementCycle(loop);
        assertEquals(1, loop.cycleCount());
        TradeAutomationLoop.TradeLoop updated = TradeTaskController.updateTradeLoop(loop, "wheat", "farmer_1");
        assertEquals(2, updated.cycleCount());
        assertEquals(
            "trade:auto:strategy=balanced:trend=stable:risk=low:cycle=2",
            TradeTaskController.tradeAutomationStatus("balanced", MarketAnalyzer.Trend.STABLE, TradeRiskManager.RiskLevel.LOW, 2)
        );
    }

    @Test
    void insuranceAlertsAndProfitReportsStayStable() {
        TradeInsurance insurance = new TradeInsurance();
        TradeAlertSystem alertSystem = new TradeAlertSystem();
        TradeProfitReport profitReport = new TradeProfitReport();

        assertEquals(5, insurance.calculatePremium(100));
        assertEquals(40, insurance.claim(50, true));
        assertTrue(insurance.isWorthInsuring(30));
        assertEquals("trade:insurance:premium=2:value=30", insurance.insuranceStatusCode(30));

        List<TradeAlertSystem.TradeAlert> alerts = alertSystem.checkAlerts(
            java.util.Map.of("wheat", 13),
            java.util.Map.of("wheat", 10)
        );
        assertEquals(1, alerts.size());
        assertEquals("trade:alert:item=wheat:type=price_surge:change=30", alertSystem.emitAlertCode(alerts.getFirst()));

        TradeProfitReport.ProfitReport report = profitReport.generateReport(List.of(
            new TradeProfitReport.TradeRecord("wheat", 3, 5, 0L),
            new TradeProfitReport.TradeRecord("carrot", 2, 4, 20L)
        ), 24000L);
        assertEquals(4, report.totalProfit());
        assertEquals("trade:report:profit=4:roi=0.80:trades=2", profitReport.toStatusCode(report));
    }
}
