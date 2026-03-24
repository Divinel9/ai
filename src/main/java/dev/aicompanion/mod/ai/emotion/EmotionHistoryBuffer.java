package dev.aicompanion.mod.ai.emotion;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public final class EmotionHistoryBuffer {
    static final int MAX_HISTORY_SIZE = 100;
    static final int PATTERN_MIN_OCCURRENCES = 3;
    static final long DAY_TICKS = 24000L;

    private final List<EmotionRecord> history = new ArrayList<>();

    public void record(EmotionState state, long tick) {
        this.history.add(new EmotionRecord(state == null ? EmotionState.CALM : state, Math.max(0L, tick)));
        while (this.history.size() > MAX_HISTORY_SIZE) {
            this.history.remove(0);
        }
    }

    public List<EmotionRecord> getHistory(int count) {
        if (count <= 0 || this.history.isEmpty()) {
            return List.of();
        }
        int start = Math.max(0, this.history.size() - count);
        return List.copyOf(this.history.subList(start, this.history.size()));
    }

    public String analyzePattern() {
        if (this.history.size() < PATTERN_MIN_OCCURRENCES) {
            return "emotion.pattern.none";
        }
        Map<EmotionState, Integer> counts = new EnumMap<>(EmotionState.class);
        for (EmotionRecord record : this.history) {
            counts.put(record.state(), counts.getOrDefault(record.state(), 0) + 1);
        }
        EmotionState dominant = counts.entrySet().stream().max(Map.Entry.comparingByValue()).map(Map.Entry::getKey).orElse(EmotionState.CALM);
        return "emotion.pattern." + dominant.name().toLowerCase();
    }

    public EmotionState getDailyEmotionAverage(long currentTick) {
        long dayStart = Math.max(0L, currentTick - DAY_TICKS);
        Map<EmotionState, Integer> counts = new EnumMap<>(EmotionState.class);
        for (EmotionRecord record : this.history) {
            if (record.tick() >= dayStart) {
                counts.put(record.state(), counts.getOrDefault(record.state(), 0) + 1);
            }
        }
        return counts.entrySet().stream().max(Map.Entry.comparingByValue()).map(Map.Entry::getKey).orElse(EmotionState.CALM);
    }

    public record EmotionRecord(EmotionState state, long tick) {
    }
}
