package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import org.junit.jupiter.api.Test;

final class ResourceValueAssessorTest {

    @Test
    void testValueAssessment() {
        ResourceValueAssessor assessor = new ResourceValueAssessor();

        assertEquals(20, assessor.assessValue("diamond", 2));
        assertEquals(8, assessor.assessValue("gold_ingot", 2));
        assertEquals(3, assessor.assessValue("stick", 3));
    }

    @Test
    void testTradeSuggestion() {
        ResourceValueAssessor assessor = new ResourceValueAssessor();

        assertEquals(
            ResourceValueAssessor.TRADE_SUGGEST_CODE + ":give=diamond:need=iron_ingot",
            assessor.suggestTrade(Map.of("diamond", 2, "cobblestone", 64), Map.of("iron_ingot", 8, "stick", 4))
        );
    }
}
