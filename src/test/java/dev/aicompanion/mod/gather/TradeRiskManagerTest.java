package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class TradeRiskManagerTest {
    @Test
    void testAssessRisk() {
        TradeRiskManager manager = new TradeRiskManager();

        assertEquals("trade:risk_assess:type=rare_buy:ratio=0.60:level=high", manager.assessRisk("rare_buy", 30, 50));
    }
}
