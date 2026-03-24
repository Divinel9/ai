package dev.aicompanion.mod.memory.compression;

import dev.aicompanion.mod.memory.MemoryEvent;
import dev.aicompanion.mod.memory.MemoryEventType;
import dev.aicompanion.mod.memory.MemorySystem;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class MemoryCompressor {
    public static final long COMPRESS_AGE_TICKS = 168000L;
    public static final long COMPRESSION_AGE_THRESHOLD_TICKS = 144000L;
    public static final int COMPRESSED_SUMMARY_MAX_LENGTH = 50;
    public static final int COMPRESS_GROUP_SIZE = 5;

    private final List<MemoryEvent> compressedMemories = new ArrayList<>();

    public MemoryCompressor() {
    }

    public static String compress(MemorySystem memorySystem, String type, long olderThanTick) {
        if (memorySystem == null || type == null || type.isBlank()) {
            return "";
        }
        MemoryEventType resolved = MemoryEventType.valueOf(type.toUpperCase(Locale.ROOT));
        List<MemoryEvent> matching = memorySystem.snapshot().stream()
            .filter(event -> event.type() == resolved)
            .filter(event -> event.gameTime() <= olderThanTick)
            .toList();
        if (matching.isEmpty()) {
            return "";
        }
        return "memory:compressed:type=" + type.toLowerCase(Locale.ROOT) + ":count=" + matching.size();
    }

    public List<MemoryEvent> compressOldMemories(List<MemoryEvent> memories, long currentTick, long ageThreshold) {
        if (memories == null || memories.isEmpty()) {
            return List.of();
        }
        long threshold = ageThreshold > 0L ? ageThreshold : COMPRESSION_AGE_THRESHOLD_TICKS;
        List<MemoryEvent> oldMemories = memories.stream()
            .filter(event -> currentTick - event.gameTime() >= threshold)
            .toList();
        if (oldMemories.isEmpty()) {
            return List.of();
        }
        String summary = buildCompressedSummary(oldMemories);
        MemoryEvent compressed = new MemoryEvent(
            MemoryEventType.REFLECTION,
            summary,
            2,
            oldMemories.stream().mapToLong(MemoryEvent::gameTime).max().orElse(currentTick),
            oldMemories.getFirst().position()
        );
        this.compressedMemories.add(0, compressed);
        return List.of(compressed);
    }

    public List<MemoryEvent> getCompressedMemories(int count) {
        if (count <= 0) {
            return List.of();
        }
        return this.compressedMemories.stream().limit(count).toList();
    }

    private static String buildCompressedSummary(List<MemoryEvent> memories) {
        String raw = "memory:compressed:count=" + memories.size() + ":sample=" + memories.getFirst().summary();
        return raw.length() <= COMPRESSED_SUMMARY_MAX_LENGTH ? raw : raw.substring(0, COMPRESSED_SUMMARY_MAX_LENGTH);
    }

    public List<MemoryEvent> compress(List<MemoryEvent> old) {
        if (old == null || old.size() < COMPRESS_GROUP_SIZE) {
            return List.of();
        }
        List<MemoryEvent> ordered = old.stream().sorted(java.util.Comparator.comparingLong(MemoryEvent::gameTime)).toList();
        List<MemoryEvent> compressed = new ArrayList<>();
        for (int index = 0; index < ordered.size(); index += COMPRESS_GROUP_SIZE) {
            List<MemoryEvent> group = ordered.subList(index, Math.min(ordered.size(), index + COMPRESS_GROUP_SIZE));
            if (group.size() < COMPRESS_GROUP_SIZE) {
                compressed.addAll(group);
                continue;
            }
            compressed.add(new MemoryEvent(
                MemoryEventType.REFLECTION,
                buildCompressedSummary(group),
                Math.max(1, group.stream().mapToInt(MemoryEvent::importance).max().orElse(1)),
                group.getLast().gameTime(),
                group.getFirst().position()
            ));
        }
        return List.copyOf(compressed);
    }
}
