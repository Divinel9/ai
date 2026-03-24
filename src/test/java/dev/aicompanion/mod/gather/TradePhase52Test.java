package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

final class TradePhase52Test {
    @Test
    void pipelineProfitAndInvestmentHelpersStayStable() {
        ProductionTradePipeline pipeline = new ProductionTradePipeline();
        TradeProfitCalculator calculator = new TradeProfitCalculator();
        InvestmentPortfolio portfolio = new InvestmentPortfolio();

        List<ProductionTradePipeline.TradeConversion> conversions = pipeline.planPipeline(List.of("wheat"), List.of("bread", "emerald"));
        assertEquals(2, conversions.size());
        assertEquals("trade:pipeline:input=wheat:output=bread:method=craft", pipeline.emitCode(conversions.getFirst()));

        assertEquals(-0.38D, Math.round(calculator.calculateProfit("diamond", 1, "emerald", 1) * 100.0D) / 100.0D);
        assertTrue(calculator.calculateProfit("wheat", 32, "emerald", 2) > 0.0D);
        assertEquals("trade:profit:route=wheat_to_emerald:ratio=0.25", calculator.emitCode("wheat_to_emerald", 0.25D));

        InvestmentPortfolio.InvestmentPlan plan = portfolio.allocate(100);
        assertEquals(30, plan.equipment());
        assertEquals(40, plan.materials());
        assertEquals(30, plan.reserve());
        assertEquals("trade:investment:equip=30:materials=40:reserve=30", portfolio.emitCode(plan));
    }

    @Test
    void economyReportHelperStaysStable() {
        EconomyReportGenerator generator = new EconomyReportGenerator();

        EconomyReportGenerator.EconomyReport report = generator.generate(100.0D, 30.0D, 50.0D);
        assertEquals(120.0D, report.netWorth());
        assertEquals("economy:report:production=100.0:consumption=30.0:trade=50.0:net=120.0", generator.toStatusCode(report));
    }

    @Test
    void historyEfficiencyAndGoalHelpersStayStable() {
        TradeHistoryRecorder recorder = new TradeHistoryRecorder();
        TradeEfficiencyEvaluator evaluator = new TradeEfficiencyEvaluator();
        TradeGoalSetter goalSetter = new TradeGoalSetter();

        recorder.record(new TradeHistoryRecorder.TradeRecord("villager_a", "wheat", 32, "emerald", 1, 20L));
        recorder.record(new TradeHistoryRecorder.TradeRecord("villager_b", "wheat", 16, "emerald", 1, 40L));
        assertEquals(2, recorder.getHistory().size());
        assertEquals(-46.0D, recorder.getTotalProfit());
        assertEquals("trade:history:count=2:profit=-46.0", recorder.emitCode());

        assertEquals(0.1D, evaluator.evaluate(10.0D, 100L));
        assertEquals("trade:efficiency:villager=villager_a:value=0.100", evaluator.emitCode("villager_a", 0.1D));

        goalSetter.setGoal(new TradeGoalSetter.TradeGoal("emerald_income", "emerald", 10, 0));
        assertFalse(goalSetter.updateProgress("bread", 3));
        assertFalse(goalSetter.updateProgress("emerald", 5));
        assertTrue(goalSetter.updateProgress("emerald", 5));
        assertEquals(
            "trade:goal:type=emerald_income:target=emerald:progress=10/10",
            goalSetter.emitCode(goalSetter.currentGoal().orElseThrow())
        );
    }
}
