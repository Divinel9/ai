package dev.aicompanion.mod.memory.importance;

import dev.aicompanion.mod.memory.MemoryEvent;

public final class ImportanceRecalculator {
    public static final float BASE_IMPORTANCE = 1.0F;
    public static final float REFERENCE_BONUS = 0.1F;
    private static final long TICKS_PER_DAY = 24000L;

    public ImportanceRecalculator() {}

    public static int recalculate(MemoryEvent event, long currentTick, int referenceCount, int relatedEventCount) {
        if (event == null) {
            return 1;
        }
        long elapsed = Math.max(0L, currentTick - event.gameTime());
        double agePenalty = elapsed / (double) TICKS_PER_DAY * 0.5D;
        double score = Math.max(BASE_IMPORTANCE, event.importance())
            + referenceCount * REFERENCE_BONUS
            + relatedEventCount * 0.05D
            - agePenalty;
        return Math.max(1, (int) Math.round(score));
    }

    public float recalculate(MemoryEvent event, long currentTick) {
        if (event == null) {
            return BASE_IMPORTANCE;
        }
        return boost(applyDecay(event.importance(), Math.max(0L, currentTick - event.gameTime())), event.type().name());
    }

    public float applyDecay(float importance, long ageTicks) {
        double decayFactor = Math.exp(-(Math.max(0L, ageTicks) / (double) TICKS_PER_DAY));
        return (float) Math.max(BASE_IMPORTANCE, importance * decayFactor);
    }

    public float boost(float importance, String reason) {
        String normalized = reason == null ? "" : reason.toLowerCase(java.util.Locale.ROOT);
        float bonus = normalized.contains("player") ? 0.3F : normalized.contains("combat") ? 0.2F : 0.1F;
        return Math.max(BASE_IMPORTANCE, importance + bonus);
    }
}
