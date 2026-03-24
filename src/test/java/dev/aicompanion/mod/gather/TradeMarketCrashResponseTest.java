package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class TradeMarketCrashResponseTest {
    @Test
    void testRespondToMarketCrash() {
        TradeMarketCrashResponse response = new TradeMarketCrashResponse();

        assertEquals("trade:crash_response:drop=0.40:action=buy_dip", response.respondToMarketCrash(0.4D, 64));
    }
}
