package dev.aicompanion.mod.task.learning;

public record LearningConfig(double learningRate, double decayRate, int maxSamples, int maxRetries) {
    public static final double DEFAULT_LEARNING_RATE = 0.1D;
    public static final double DEFAULT_DECAY_RATE = 0.01D;
    public static final int DEFAULT_MAX_SAMPLES = 1000;
    public static final int DEFAULT_MAX_RETRIES = 3;

    public LearningConfig {
        learningRate = Math.max(0.01D, Math.min(1.0D, learningRate));
        decayRate = Math.max(0.0D, Math.min(1.0D, decayRate));
        maxSamples = Math.max(1, maxSamples);
        maxRetries = Math.max(0, maxRetries);
    }

    public LearningConfig(double learningRate, double decayRate, int maxSamples) {
        this(learningRate, decayRate, maxSamples, DEFAULT_MAX_RETRIES);
    }

    public static LearningConfig defaults() {
        return new LearningConfig(DEFAULT_LEARNING_RATE, DEFAULT_DECAY_RATE, DEFAULT_MAX_SAMPLES, DEFAULT_MAX_RETRIES);
    }

    public double getLearningRate() {
        return this.learningRate;
    }

    public double getDecayRate() {
        return this.decayRate;
    }

    public int getMaxRetries() {
        return this.maxRetries;
    }

    public LearningConfig setLearningRate(double rate) {
        double clamped = Math.max(0.01D, Math.min(1.0D, rate));
        return new LearningConfig(clamped, this.decayRate, this.maxSamples, this.maxRetries);
    }
}
