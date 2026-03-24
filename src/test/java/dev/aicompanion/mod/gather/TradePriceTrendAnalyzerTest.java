package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

final class TradePriceTrendAnalyzerTest {
    @Test
    void testAnalyzeTrend() {
        TradePriceTrendAnalyzer analyzer = new TradePriceTrendAnalyzer();

        assertEquals("trade:price_trend:item=bread:trend=stable", analyzer.analyzeTrend("bread", List.of(2, 3, 5)));
    }
}
