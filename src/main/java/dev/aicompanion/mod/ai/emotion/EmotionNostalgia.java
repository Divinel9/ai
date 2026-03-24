package dev.aicompanion.mod.ai.emotion;

public final class EmotionNostalgia {
    public NostalgiaPulse evaluate(String locationKey, long ticksSinceVisit, boolean anchoredMemory, boolean sharedAdventure) {
        double score = anchoredMemory ? 0.5D : 0.2D;
        score += sharedAdventure ? 0.3D : 0.0D;
        score += ticksSinceVisit >= 24000L ? 0.2D : 0.0D;
        return new NostalgiaPulse(locationKey == null ? "unknown" : locationKey, Math.min(1.0D, score), score >= 0.7D);
    }

    public record NostalgiaPulse(String locationKey, double intensity, boolean reminiscing) {
    }
}
