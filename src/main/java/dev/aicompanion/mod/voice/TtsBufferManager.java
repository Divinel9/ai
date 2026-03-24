package dev.aicompanion.mod.voice;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.Optional;

public final class TtsBufferManager {
    static final int MAX_BUFFER_CHUNKS = 50;
    static final int CHUNK_SIZE_BYTES = 4096;
    static final int UNDERRUN_THRESHOLD_CHUNKS = 3;
    static final int MIN_CHUNK_SIZE = 1024;
    static final int MAX_CHUNK_SIZE = 8192;
    static final int TARGET_LATENCY_MS = 100;

    private final Deque<byte[]> chunks = new ArrayDeque<>();

    public void addChunk(byte[] audioData) {
        if (audioData == null || audioData.length == 0) {
            return;
        }
        this.chunks.addLast(Arrays.copyOf(audioData, audioData.length));
        while (this.chunks.size() > MAX_BUFFER_CHUNKS) {
            this.chunks.removeFirst();
        }
    }

    public Optional<byte[]> getNextChunk() {
        byte[] next = this.chunks.pollFirst();
        return next == null ? Optional.empty() : Optional.of(next);
    }

    public boolean isBufferUnderrun() {
        return this.chunks.size() < UNDERRUN_THRESHOLD_CHUNKS;
    }

    public int getBufferLevel() {
        return this.chunks.size();
    }

    public int optimizeChunkSize(int latencyMs, int sampleRate) {
        int effectiveLatency = latencyMs <= 0 ? TARGET_LATENCY_MS : latencyMs;
        int effectiveSampleRate = sampleRate <= 0 ? 16_000 : sampleRate;
        int computed = (effectiveSampleRate * effectiveLatency / 1000) * 2;
        return Math.max(MIN_CHUNK_SIZE, Math.min(MAX_CHUNK_SIZE, computed));
    }
}
