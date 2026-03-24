package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

final class UtilityBatchProcessorTest {
    @Test
    void testProcessBatch() {
        UtilityBatchProcessor processor = new UtilityBatchProcessor();
        assertEquals("utility:batch:tasks=3:concurrent=3:first=fuel_furnace", processor.processBatch(List.of("fuel_furnace", "repair", "organize"), 3));
    }
}
