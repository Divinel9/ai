package dev.aicompanion.mod.memory.compression;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.memory.MemoryEvent;
import dev.aicompanion.mod.memory.MemoryEventType;
import dev.aicompanion.mod.memory.MemorySystem;
import java.util.List;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class MemoryCompressorTest {
    @Test
    void summarizesOlderEvents() {
        MemorySystem memory = new MemorySystem();
        for (int i = 0; i < 30; i++) {
            memory.record(MemoryEventType.OBSERVATION, "old:event:" + i, 1, i, BlockPos.ORIGIN);
        }

        assertTrue(MemoryCompressor.compress(memory, "observation", MemoryCompressor.COMPRESS_AGE_TICKS).startsWith("memory:compressed"));
    }

    @Test
    void testMemoryCompression() {
        MemoryCompressor compressor = new MemoryCompressor();
        List<MemoryEvent> compressed = compressor.compressOldMemories(List.of(
            new MemoryEvent(MemoryEventType.OBSERVATION, "old:event:a", 1, 0L, BlockPos.ORIGIN),
            new MemoryEvent(MemoryEventType.OBSERVATION, "old:event:b", 1, 10L, BlockPos.ORIGIN)
        ), 200000L, MemoryCompressor.COMPRESSION_AGE_THRESHOLD_TICKS);

        assertEquals(1, compressed.size());
        assertTrue(compressed.getFirst().summary().startsWith("memory:compressed"));
    }

    @Test
    void testCompressedRetrieval() {
        MemoryCompressor compressor = new MemoryCompressor();
        compressor.compressOldMemories(List.of(
            new MemoryEvent(MemoryEventType.OBSERVATION, "old:event:a", 1, 0L, BlockPos.ORIGIN)
        ), 200000L, MemoryCompressor.COMPRESSION_AGE_THRESHOLD_TICKS);

        assertEquals(1, compressor.getCompressedMemories(2).size());
    }
}
