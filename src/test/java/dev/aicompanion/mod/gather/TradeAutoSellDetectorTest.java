package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import org.junit.jupiter.api.Test;

final class TradeAutoSellDetectorTest {
    @Test
    void testDetectAutoSellCandidates() {
        TradeAutoSellDetector detector = new TradeAutoSellDetector();

        assertEquals(
            "trade:auto_sell:candidates=2:first=carrot",
            detector.emitCode(detector.detectAutoSellCandidates(Map.of("wheat", 160, "carrot", 200, "bread", 16), 128))
        );
    }
}
