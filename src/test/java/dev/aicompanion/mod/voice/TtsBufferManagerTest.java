package dev.aicompanion.mod.voice;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class TtsBufferManagerTest {
    @Test
    void testChunkBuffering() {
        TtsBufferManager manager = new TtsBufferManager();
        manager.addChunk(new byte[] {1, 2, 3});
        assertEquals(1, manager.getBufferLevel());
        assertTrue(manager.getNextChunk().isPresent());
    }

    @Test
    void testBufferUnderrunDetection() {
        TtsBufferManager manager = new TtsBufferManager();
        manager.addChunk(new byte[] {1});
        assertTrue(manager.isBufferUnderrun());
    }

    @Test
    void testChunkSizeOptimization() {
        TtsBufferManager manager = new TtsBufferManager();
        int chunkSize = manager.optimizeChunkSize(100, 16_000);
        assertTrue(chunkSize >= 1024);
        assertTrue(chunkSize <= 8192);
    }
}
