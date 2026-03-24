package dev.aicompanion.mod.ai.emotion;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

public final class EmotionTriggerHistory {
    private static final int HISTORY_LIMIT = 12;

    private final Deque<TriggerRecord> history = new ArrayDeque<>();

    public TriggerRecord record(String trigger, EmotionState emotion, long tick) {
        TriggerRecord record = new TriggerRecord(trigger == null ? "unknown" : trigger, emotion == null ? EmotionState.CALM : emotion, tick);
        this.history.addLast(record);
        while (this.history.size() > HISTORY_LIMIT) {
            this.history.removeFirst();
        }
        return record;
    }

    public List<TriggerRecord> recent() {
        return List.copyOf(this.history);
    }

    public record TriggerRecord(String trigger, EmotionState emotion, long tick) {
    }
}
