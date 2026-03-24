package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

final class TradeProfessionCatalogTest {
    @Test
    void testRankProfessions() {
        TradeProfessionCatalog catalog = new TradeProfessionCatalog();

        assertEquals(List.of("farmer", "librarian", "toolsmith"), catalog.rankProfessions(List.of("toolsmith", "librarian", "farmer")));
    }
}
