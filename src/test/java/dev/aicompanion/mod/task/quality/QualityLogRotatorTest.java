package dev.aicompanion.mod.task.quality;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

final class QualityLogRotatorTest {
    @Test
    void testOldEntriesRemoved() {
        List<QualityLogEntry> logs = new ArrayList<>(List.of(
            new QualityLogEntry(1L, "a", 0.1f, "quality:a"),
            new QualityLogEntry(2L, "b", 0.2f, "quality:b"),
            new QualityLogEntry(3L, "c", 0.3f, "quality:c")
        ));

        new QualityLogRotator().rotate(logs, 2);

        assertEquals(2, logs.size());
        assertEquals(2L, logs.get(0).tick());
    }
}
