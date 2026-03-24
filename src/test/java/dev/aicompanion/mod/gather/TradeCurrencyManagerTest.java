package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class TradeCurrencyManagerTest {
    @Test
    void testCheckReserve() {
        TradeCurrencyManager manager = new TradeCurrencyManager();

        assertEquals("trade:reserve_check:current=6:min=10:low=true", manager.checkReserve(6));
    }
}
