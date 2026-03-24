package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class TradeEconomicReportTest {
    @Test
    void testGenerateReport() {
        TradeEconomicReport report = new TradeEconomicReport();

        assertEquals(
            "trade:economic_report:balance=48:trades=12:profit_rate=0.35:channel=trade.report.profit",
            report.generateReport(48, 12, 0.35D)
        );
    }
}
