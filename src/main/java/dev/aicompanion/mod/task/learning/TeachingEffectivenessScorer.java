package dev.aicompanion.mod.task.learning;

import java.util.Locale;
import java.util.Map;

public final class TeachingEffectivenessScorer {
    public static final float EFFECTIVENESS_DECAY_FACTOR = 0.95f;
    private static final float MIN_EFFECTIVENESS = 0.0f;
    private static final float MAX_EFFECTIVENESS = 1.0f;
    private static final Map<String, Float> METHOD_WEIGHTS = Map.of(
        "demo", 1.0f,
        "instruction", 0.9f,
        "observation", 0.8f,
        "trial", 0.7f
    );

    public float scoreEffectiveness(String teachingMethod, String skillName, float levelGain) {
        float methodWeight = METHOD_WEIGHTS.getOrDefault(normalize(teachingMethod), 0.65f);
        float safeLevelGain = Math.max(0.0f, levelGain);
        float skillBonus = normalize(skillName).contains("combat") ? 0.95f : 1.0f;
        float score = methodWeight * skillBonus * safeLevelGain * EFFECTIVENESS_DECAY_FACTOR;
        return clamp(score, MIN_EFFECTIVENESS, MAX_EFFECTIVENESS);
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }
}
