package dev.aicompanion.mod.voice;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class VoiceQueueOverflowHandler {
    public OverflowResult trim(List<QueuedVoice> queue, int maxSize) {
        if (queue == null || queue.isEmpty() || maxSize <= 0) {
            return new OverflowResult(List.of(), queue == null ? 0 : queue.size(), false);
        }
        List<QueuedVoice> sorted = new ArrayList<>(queue);
        sorted.sort(Comparator
            .comparingInt((QueuedVoice item) -> item.context().priorityWeight()).reversed()
            .thenComparingLong(QueuedVoice::queuedTick));
        List<QueuedVoice> kept = sorted.subList(0, Math.min(maxSize, sorted.size()));
        int droppedCount = Math.max(0, sorted.size() - kept.size());
        boolean droppedLowLatency = sorted.stream()
            .skip(kept.size())
            .anyMatch(item -> item.context().forcesLowLatency());
        return new OverflowResult(List.copyOf(kept), droppedCount, droppedLowLatency);
    }

    public record QueuedVoice(String text, TtsPriorityContext context, long queuedTick) {
    }

    public record OverflowResult(List<QueuedVoice> kept, int droppedCount, boolean droppedLowLatency) {
    }
}
