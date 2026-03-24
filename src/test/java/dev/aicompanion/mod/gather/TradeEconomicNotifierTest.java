package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import org.junit.jupiter.api.Test;

final class TradeEconomicNotifierTest {
    @Test
    void testGenerateNotification() {
        TradeEconomicNotifier notifier = new TradeEconomicNotifier();

        assertEquals(
            "trade:econ_notify:event=low_balance:value=6:channel=trade.notify.low_balance",
            notifier.generateNotification("low_balance", Map.of("balance", 6, "value", 6))
        );
    }
}
