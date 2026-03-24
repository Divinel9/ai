package dev.aicompanion.mod.ai.emotion;

import java.util.EnumMap;
import java.util.Map;

public final class EmotionInfluenceMap {
    public InfluenceSnapshot map(boolean night, boolean storm, boolean hostileNearby, boolean safeShelter) {
        Map<EmotionState, Double> weights = new EnumMap<>(EmotionState.class);
        weights.put(EmotionState.CALM, safeShelter ? 0.8D : 0.2D);
        weights.put(EmotionState.ALERT, hostileNearby ? 0.9D : storm ? 0.4D : 0.1D);
        weights.put(EmotionState.AFRAID, night && hostileNearby ? 0.85D : storm ? 0.35D : 0.05D);
        weights.put(EmotionState.HAPPY, safeShelter && !storm ? 0.5D : 0.1D);
        EmotionState dominant = weights.entrySet().stream()
            .max(Map.Entry.comparingByValue())
            .map(Map.Entry::getKey)
            .orElse(EmotionState.CALM);
        return new InfluenceSnapshot(Map.copyOf(weights), dominant);
    }

    public record InfluenceSnapshot(Map<EmotionState, Double> weights, EmotionState dominantEmotion) {
    }
}
