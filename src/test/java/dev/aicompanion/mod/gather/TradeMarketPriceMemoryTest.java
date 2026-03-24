package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class TradeMarketPriceMemoryTest {
    @Test
    void testRecordAndGetPrice() {
        TradeMarketPriceMemory memory = new TradeMarketPriceMemory();
        memory.recordPrice("bread", 3, 100L);
        memory.recordPrice("bread", 5, 200L);

        assertEquals(4.0D, memory.getAveragePrice("bread"));
        String code = memory.emitCode("bread");
        assertTrue(code.startsWith("trade:price_memory:item=bread:avg=4.00:entries=2"));
    }
}
