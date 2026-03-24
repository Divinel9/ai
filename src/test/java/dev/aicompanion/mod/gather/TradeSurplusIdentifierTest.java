package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import org.junit.jupiter.api.Test;

final class TradeSurplusIdentifierTest {
    @Test
    void testIdentifySurplus() {
        TradeSurplusIdentifier identifier = new TradeSurplusIdentifier();

        assertEquals(
            "trade:surplus:count=1:first=wheat",
            identifier.emitCode(identifier.identifySurplus(Map.of("wheat", 100, "bread", 10), Map.of("wheat", 40, "bread", 8)))
        );
    }
}
