package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

final class TradeEfficiencyComparatorTest {
    @Test
    void testComparePrices() {
        TradeEfficiencyComparator comparator = new TradeEfficiencyComparator();

        assertEquals("trade:compare:item=bread:best=merchant_b:price=3", comparator.comparePrices("bread", List.of("merchant_a:5", "merchant_b:3", "merchant_c:4")));
    }
}
