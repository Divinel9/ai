package dev.aicompanion.mod.task.learning;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

final class SkillCategoryGrouperTest {
    @Test
    void testSkillsGroupedByCategory() {
        Map<String, List<String>> grouped = new SkillCategoryGrouper().groupByCategory(
            List.of("mining", "building", "combat", "memory")
        );

        assertEquals(List.of("mining"), grouped.get("mining"));
        assertEquals(List.of("building"), grouped.get("building"));
        assertEquals(List.of("combat"), grouped.get("combat"));
        assertEquals(List.of("memory"), grouped.get("memory"));
    }
}
