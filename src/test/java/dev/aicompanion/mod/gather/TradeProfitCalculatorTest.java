package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

final class TradeProfitCalculatorTest {
    @Test
    void testIdentifyProfitableTrades() {
        TradeProfitCalculator calculator = new TradeProfitCalculator();

        assertEquals(
            List.of("enchanted_book:0.80", "bread:0.35"),
            calculator.identifyProfitableTrades(List.of("bread:0.35", "stick:0.10", "enchanted_book:0.80"))
        );
    }
}
