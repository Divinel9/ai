package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

final class FarmingFieldPrioritizerTest {
    @Test
    void testRankFields() {
        FarmingFieldPrioritizer prioritizer = new FarmingFieldPrioritizer();
        prioritizer.registerFieldPriority("field_c", 1, 20.0D);
        prioritizer.registerFieldPriority("field_a", FarmingFieldPrioritizer.PRIORITY_URGENT, 10.0D);
        prioritizer.registerFieldPriority("field_b", 1, 40.0D);

        List<String> ranked = prioritizer.rankFields(List.of("field_b", "field_c", "field_a"));

        assertEquals(List.of("field_a", "field_b", "field_c"), ranked);
    }
}
