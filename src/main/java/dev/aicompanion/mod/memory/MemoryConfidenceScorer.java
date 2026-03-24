package dev.aicompanion.mod.memory;

public final class MemoryConfidenceScorer {
    public static final float INITIAL_CONFIDENCE = 0.8F;
    public static final float CONFIDENCE_DECAY_RATE = 0.01F;
    public static final float VERIFICATION_BOOST = 0.1F;
    private static final long CONFIDENCE_DECAY_TICK_STEP = 12000L;

    public float scoreConfidence(MemoryEvent event, long currentTick, int verificationCount) {
        if (event == null) {
            return 0.0F;
        }
        long age = Math.max(0L, currentTick - event.gameTime());
        float decay = (age / (float) CONFIDENCE_DECAY_TICK_STEP) * CONFIDENCE_DECAY_RATE;
        float confidence = INITIAL_CONFIDENCE - decay + verificationCount * VERIFICATION_BOOST;
        confidence += Math.max(0.0F, event.importance() - 3) * 0.05F;
        return Math.max(0.0F, Math.min(1.0F, confidence));
    }

    public float scoreConfidence(MemoryEvent event, long currentTick) {
        return scoreConfidence(event, currentTick, 0);
    }

    public double score(MemoryEvent event) {
        if (event == null) {
            return 0.0D;
        }
        return Math.max(0.0D, Math.min(1.0D, scoreConfidence(event, event.gameTime(), 0)));
    }
}
