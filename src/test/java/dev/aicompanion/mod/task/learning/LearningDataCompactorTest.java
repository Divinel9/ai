package dev.aicompanion.mod.task.learning;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

final class LearningDataCompactorTest {
    @Test
    void compactorMergesDuplicatePatternsAndKeepsRecentHighValueSignals() {
        LearningDataCompactor compactor = new LearningDataCompactor();
        Map<String, List<Object>> raw = new LinkedHashMap<>();
        raw.put("mine", List.of(
            "iron vein",
            "iron vein",
            "iron vein",
            "coal",
            "coal",
            Map.of("biome", "cave", "depth", -54),
            Map.of("depth", -54, "biome", "cave"),
            "diamond branch"
        ));

        Map<String, List<Object>> compacted = compactor.compact(raw, 3);

        assertEquals(3, compacted.get("mine").size());
        assertTrue(compacted.get("mine").contains("iron vein"));
        assertTrue(compacted.get("mine").contains("diamond branch"));
        assertTrue(compacted.get("mine").stream().anyMatch(value -> value instanceof Map<?, ?>));
        assertTrue(compactor.shouldCompact(700, 100));
        assertTrue(compactor.shouldCompactAt(24000L, 700, 100));
        assertTrue(compactor.getCompactionRatio(8, compacted.get("mine").size()) > 0.5D);
    }
}
