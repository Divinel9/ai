package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.Test;

final class CombatMemorySummaryTest {
    @Test
    void summarizesTopThreeDefeatedTypes() {
        Map<String, Integer> types = Map.of("zombie", 5, "skeleton", 3, "creeper", 7, "spider", 1);
        String summary = CombatController.summarizeDefeatedTypes(types);

        assertTrue(summary.contains("creeper 7마리"), summary);
        assertTrue(summary.contains("zombie 5마리"), summary);
        assertTrue(summary.contains("skeleton 3마리"), summary);
    }

    @Test
    void returnsNoneForEmptyMap() {
        assertEquals("없음", CombatController.summarizeDefeatedTypes(Map.of()));
    }
}
