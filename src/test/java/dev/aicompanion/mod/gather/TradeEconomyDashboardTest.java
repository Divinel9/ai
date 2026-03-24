package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

final class TradeEconomyDashboardTest {
    @Test
    void testGenerateDashboard() {
        TradeEconomyDashboard dashboard = new TradeEconomyDashboard();

        assertEquals(
            "trade:dashboard:balance=64:trades=18:top=mending_book:status=trade.dashboard.ok",
            dashboard.generateDashboard(64, 18, List.of("mending_book", "bread"))
        );
    }
}
