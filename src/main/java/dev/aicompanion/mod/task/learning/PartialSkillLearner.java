package dev.aicompanion.mod.task.learning;

public final class PartialSkillLearner {
    public static final float PARTIAL_LEARNING_FACTOR = 0.5f;

    public float learnPartial(String skillName, float completionPercent) {
        if (skillName == null || skillName.isBlank()) {
            return 0.0f;
        }
        float safeCompletion = Math.max(0.0f, Math.min(1.0f, completionPercent));
        return safeCompletion * PARTIAL_LEARNING_FACTOR;
    }
}
