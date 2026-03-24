package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class TradeGoldEconomyTest {
    @Test
    void testTrackGoldReserve() {
        TradeGoldEconomy economy = new TradeGoldEconomy();
        int goldTotal = economy.trackGoldReserve(5, 4);

        assertEquals(49, goldTotal);
        assertEquals("trade:gold_economy:gold_total=49:emerald_value=5", economy.emitCode(goldTotal));
    }
}
