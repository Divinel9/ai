package dev.aicompanion.mod.voice;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

final class VoiceBatchProcessorTest {
    @Test
    void groupsLinesIntoRequestedBatchSize() {
        VoiceBatchProcessor processor = new VoiceBatchProcessor();
        VoiceBatchProcessor.BatchPlan plan = processor.batch(List.of("one", "two", "three"), TtsPriorityContext.NORMAL, 2);
        assertEquals(2, plan.batches().size());
    }
}
