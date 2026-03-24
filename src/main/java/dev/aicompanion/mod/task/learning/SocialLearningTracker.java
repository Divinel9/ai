package dev.aicompanion.mod.task.learning;

public final class SocialLearningTracker {
    public static final float SOCIAL_LEARNING_RATE = 0.06f;

    public float learnSocially(String skillName, float playerDemonstrationQuality) {
        if (skillName == null || skillName.isBlank()) {
            return 0.0f;
        }
        float safeQuality = Math.max(0.0f, Math.min(1.0f, playerDemonstrationQuality));
        return SOCIAL_LEARNING_RATE * safeQuality;
    }
}
