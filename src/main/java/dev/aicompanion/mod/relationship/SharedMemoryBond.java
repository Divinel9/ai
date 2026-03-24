package dev.aicompanion.mod.relationship;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

public final class SharedMemoryBond {
    private final Deque<String> memories = new ArrayDeque<>();

    public BondRecord record(String memoryId, String category, int trustGain) {
        String id = memoryId == null || memoryId.isBlank() ? "memory" : memoryId;
        this.memories.addLast(id + ":" + (category == null ? "general" : category));
        while (this.memories.size() > 20) {
            this.memories.removeFirst();
        }
        double strength = Math.min(1.0D, this.memories.size() / 20.0D + Math.max(0, trustGain) / 100.0D);
        return new BondRecord(List.copyOf(this.memories), strength);
    }

    public record BondRecord(List<String> memories, double strength) {
    }
}
