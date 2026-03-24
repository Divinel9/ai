package dev.aicompanion.mod.task.learning;

public final class LearningConfidence {
    static final int MIN_SAMPLES_FOR_CONFIDENCE = 10;
    private static final int RELIABLE_THRESHOLD = 7;

    public double confidenceForSamples(int samples) {
        return Math.max(0.0D, Math.min(1.0D, samples / (double) MIN_SAMPLES_FOR_CONFIDENCE));
    }

    public double getConfidence(String skill, int attempts, int successes) {
        if (attempts <= 0 || successes <= 0) {
            return 0.0D;
        }
        double sampleConfidence = confidenceForSamples(attempts);
        double successRate = Math.max(0.0D, Math.min(1.0D, successes / (double) attempts));
        return Math.max(0.0D, Math.min(1.0D, sampleConfidence * successRate));
    }

    public boolean isReliable(double confidence) {
        return confidence >= RELIABLE_THRESHOLD / 10.0D;
    }

    public boolean shouldRetrain(double confidence, int recentFailures) {
        return confidence < 0.5D || recentFailures >= 3;
    }
}
