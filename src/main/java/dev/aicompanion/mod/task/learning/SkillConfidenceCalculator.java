package dev.aicompanion.mod.task.learning;

public final class SkillConfidenceCalculator {
    public static final int MIN_SAMPLES_FOR_CONFIDENCE = 5;
    public static final double RECENCY_WEIGHT = 0.6D;
    public static final double CONSISTENCY_WEIGHT = 0.4D;
    public static final float CONFIDENCE_BASE = 0.3f;

    public float calculateConfidence(String skillName, int level, int totalAttempts, int recentSuccessRate) {
        int safeLevel = Math.max(0, level);
        int safeAttempts = Math.max(0, totalAttempts);
        int safeRecentSuccess = Math.max(0, Math.min(100, recentSuccessRate));
        double sampleCoverage = Math.min(1.0D, safeAttempts / (double) MIN_SAMPLES_FOR_CONFIDENCE);
        double recencyScore = safeRecentSuccess / 100.0D;
        double expectedPerformance = Math.min(1.0D, safeLevel / 100.0D);
        double consistencyScore = 1.0D - Math.min(1.0D, Math.abs(expectedPerformance - recencyScore));
        double confidence = (recencyScore * RECENCY_WEIGHT) + (consistencyScore * CONSISTENCY_WEIGHT);
        confidence = Math.max(CONFIDENCE_BASE * Math.max(0.25D, sampleCoverage), confidence * sampleCoverage);
        return (float) Math.max(0.0D, Math.min(1.0D, confidence));
    }
}
