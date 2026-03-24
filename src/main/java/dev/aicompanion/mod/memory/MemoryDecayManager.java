package dev.aicompanion.mod.memory;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class MemoryDecayManager {
    public static final long DECAY_HALF_LIFE_TICKS = 72000L;
    public static final float MIN_IMPORTANCE_AFTER_DECAY = 0.05F;
    public static final float EXEMPT_IMPORTANCE_THRESHOLD = 0.9F;
    public static final double DECAY_RATE = 0.00001D;
    public static final double MIN_IMPORTANCE = 0.01D;
    public static final int PRUNE_COOLDOWN_TICKS = 6000;

    private final MemoryImportanceScorer importanceScorer = new MemoryImportanceScorer();
    private long lastPruneTick = Long.MIN_VALUE;

    public Map<String, Float> applyTimeDecay(List<MemoryEvent> memories, long currentTick) {
        if (memories == null || memories.isEmpty()) {
            return Map.of();
        }
        Map<String, Float> decayedScores = new HashMap<>();
        for (MemoryEvent event : memories) {
            if (event == null) {
                continue;
            }
            float baseScore = this.importanceScorer.scoreImportance(event);
            float decayedScore = isDecayExempt(event)
                ? Math.max(baseScore, EXEMPT_IMPORTANCE_THRESHOLD)
                : decayScore(baseScore, Math.max(0L, currentTick - event.gameTime()));
            decayedScores.put(memoryId(event), decayedScore);
        }
        return decayedScores;
    }

    public boolean isDecayExempt(MemoryEvent event) {
        if (event == null) {
            return false;
        }
        String summary = event.summary() == null ? "" : event.summary().toLowerCase(Locale.ROOT);
        return this.importanceScorer.scoreImportance(event) >= EXEMPT_IMPORTANCE_THRESHOLD
            || summary.contains("boss")
            || summary.contains("discovered")
            || summary.contains("milestone");
    }

    private static float decayScore(float baseScore, long ageTicks) {
        double decayFactor = Math.pow(0.5D, (double) ageTicks / DECAY_HALF_LIFE_TICKS);
        return (float) Math.max(MIN_IMPORTANCE_AFTER_DECAY, baseScore * decayFactor);
    }

    private static String memoryId(MemoryEvent event) {
        return event.type().name() + ":" + event.gameTime() + ":" + event.summary();
    }

    public double applyDecay(MemoryEvent event, long currentTick) {
        if (event == null) {
            return 0.0D;
        }
        long ageTicks = Math.max(0L, currentTick - event.gameTime());
        double base = this.importanceScorer.computeImportance(event);
        double decayed = base * Math.exp(-DECAY_RATE * ageTicks);
        return Math.max(MIN_IMPORTANCE, decayed);
    }

    public List<MemoryEvent> pruneDecayed(List<MemoryEvent> memories) {
        return pruneDecayed(memories, Long.MAX_VALUE);
    }

    public List<MemoryEvent> pruneDecayed(List<MemoryEvent> memories, long currentTick) {
        if (memories == null || memories.isEmpty()) {
            return List.of();
        }
        if (currentTick != Long.MAX_VALUE && this.lastPruneTick != Long.MIN_VALUE && currentTick - this.lastPruneTick < PRUNE_COOLDOWN_TICKS) {
            return List.copyOf(memories);
        }
        if (currentTick != Long.MAX_VALUE) {
            this.lastPruneTick = currentTick;
        }
        return memories.stream()
            .filter(event -> applyDecay(event, currentTick == Long.MAX_VALUE ? event.gameTime() : currentTick) > MIN_IMPORTANCE)
            .toList();
    }
}
