package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class TradeAlertSystemTest {
    @Test
    void testAlertRareTrade() {
        TradeAlertSystem alertSystem = new TradeAlertSystem();

        assertEquals(
            "trade:alert_rare:item=mending:merchant=merchant_a:channel=trade.alert.rare",
            alertSystem.alertRareTrade("mending", "merchant_a")
        );
    }
}
