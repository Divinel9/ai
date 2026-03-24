package dev.aicompanion.mod.task.learning;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

final class LearningDataCompressorV2Test {
    @Test
    void testOldDataCompressed() {
        var outcomes = java.util.stream.IntStream.range(0, 60)
            .mapToObj(index -> new ActionOutcome("mine_iron", "y11", index % 2 == 0))
            .toList();

        LearningDataCompressorV2.CompressedData compressed =
            new LearningDataCompressorV2().compress(Map.of("mining", outcomes), 50);

        assertEquals(50, compressed.data().get("mining").size());
        assertEquals(10, compressed.removedEntries());
    }
}
