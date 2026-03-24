package dev.aicompanion.mod.voice;

import java.util.Comparator;
import java.util.Optional;
import java.util.PriorityQueue;

public final class VoicePriorityQueue {
    static final int MAX_QUEUE_SIZE = 10;
    static final int VOICE_QUEUE_MAX = 10;
    static final long VOICE_QUEUE_EXPIRE_TICKS = 100L;

    private final PriorityQueue<Entry> queue = new PriorityQueue<>(Comparator
        .comparingInt(Entry::priority)
        .thenComparingLong(Entry::queuedTick));

    public void enqueue(VoiceReplyRequest request, TtsPriorityContext context) {
        if (request == null) {
            return;
        }
        this.queue.add(new Entry(request, priority(context), 0L));
        while (this.queue.size() > MAX_QUEUE_SIZE) {
            this.queue.poll();
        }
    }

    public void enqueueVoiceCommand(String transcription, TtsPriorityContext priority, long tick) {
        if (transcription == null || transcription.isBlank()) {
            return;
        }
        this.queue.add(new Entry(new VoiceReplyRequest(null, null, transcription, "ko", false), priority(priority), tick));
        trimExpired(tick);
        while (this.queue.size() > VOICE_QUEUE_MAX) {
            this.queue.poll();
        }
    }

    public Optional<VoiceReplyRequest> dequeue() {
        Entry entry = this.queue.stream().max(Comparator.comparingInt(Entry::priority)).orElse(null);
        if (entry != null) {
            this.queue.remove(entry);
        }
        return entry == null ? Optional.empty() : Optional.of(entry.request());
    }

    public int size() {
        return this.queue.size();
    }

    public void clear() {
        this.queue.clear();
    }

    public void trimExpired(long currentTick) {
        this.queue.removeIf(entry -> entry.queuedTick() > 0L && currentTick - entry.queuedTick() > VOICE_QUEUE_EXPIRE_TICKS);
    }

    private int priority(TtsPriorityContext context) {
        return switch (context == null ? TtsPriorityContext.NORMAL : context) {
            case COMBAT -> 4;
            case ALERT -> 3;
            case NORMAL -> 2;
            case CASUAL -> 1;
        };
    }

    private record Entry(VoiceReplyRequest request, int priority, long queuedTick) {
    }
}
