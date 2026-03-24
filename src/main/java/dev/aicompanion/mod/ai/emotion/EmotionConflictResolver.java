package dev.aicompanion.mod.ai.emotion;

public final class EmotionConflictResolver {
    public ConflictOutcome resolve(EmotionState primary, EmotionState secondary, float primaryIntensity, float secondaryIntensity) {
        EmotionState left = primary == null ? EmotionState.CALM : primary;
        EmotionState right = secondary == null ? EmotionState.CALM : secondary;
        if (primaryIntensity > secondaryIntensity) {
            return new ConflictOutcome(left, right, primaryIntensity - secondaryIntensity);
        }
        if (secondaryIntensity > primaryIntensity) {
            return new ConflictOutcome(right, left, secondaryIntensity - primaryIntensity);
        }
        EmotionState dominant = left.priority() >= right.priority() ? left : right;
        EmotionState suppressed = dominant == left ? right : left;
        return new ConflictOutcome(dominant, suppressed, 0.0F);
    }

    public record ConflictOutcome(EmotionState dominant, EmotionState suppressed, float intensityGap) {
    }
}
