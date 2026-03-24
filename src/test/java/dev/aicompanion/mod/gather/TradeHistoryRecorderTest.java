package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class TradeHistoryRecorderTest {
    @Test
    void testLogTrade() {
        TradeHistoryRecorder recorder = new TradeHistoryRecorder();
        recorder.logTrade("merchant_a", "bread", 4, 2, 100L);

        assertEquals("trade:history:count=1:profit=2.0", recorder.emitCode());
    }
}
