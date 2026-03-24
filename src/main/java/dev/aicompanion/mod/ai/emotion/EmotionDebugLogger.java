package dev.aicompanion.mod.ai.emotion;

import java.util.ArrayList;
import java.util.List;

public final class EmotionDebugLogger {
    static final String DEBUG_LOG_ENABLED_KEY = "emotion.debug";
    static final int MAX_DEBUG_ENTRIES = 500;

    private final List<DebugEntry> entries = new ArrayList<>();

    public void logTransition(EmotionState from, EmotionState to, String trigger, double impact) {
        this.entries.add(new DebugEntry(from == null ? EmotionState.CALM : from, to == null ? EmotionState.CALM : to, trigger == null ? "emotion.trigger.none" : trigger, impact));
        while (this.entries.size() > MAX_DEBUG_ENTRIES) {
            this.entries.remove(0);
        }
    }

    public String generateDebugReport() {
        if (this.entries.isEmpty()) {
            return "emotion.debug.empty";
        }
        EmotionState dominant = this.entries.stream()
            .map(DebugEntry::to)
            .reduce((left, right) -> right)
            .orElse(EmotionState.CALM);
        double averageImpact = this.entries.stream().mapToDouble(DebugEntry::impact).average().orElse(0.0D);
        return "emotion.debug:count=" + this.entries.size()
            + ":dominant=" + dominant.name().toLowerCase()
            + ":avg_impact=" + averageImpact;
    }

    public List<DebugEntry> getEntries() {
        return List.copyOf(this.entries);
    }

    public record DebugEntry(EmotionState from, EmotionState to, String trigger, double impact) {
    }
}
