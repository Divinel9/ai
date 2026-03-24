package dev.aicompanion.mod.voice;

public final class MicSensitivityAdjuster {
    static final double MIN_SENSITIVITY = 0.1D;
    static final double MAX_SENSITIVITY = 1.0D;
    static final int CALIBRATION_SAMPLE_COUNT = 50;
    static final double CALIBRATION_MARGIN = 1.2D;

    public double adjustSensitivity(double ambientNoiseLevel) {
        double normalized = Math.max(0.0D, Math.min(1.0D, ambientNoiseLevel));
        return Math.max(MIN_SENSITIVITY, MAX_SENSITIVITY - normalized);
    }

    public double calibrate(double[] noiseSamples) {
        if (noiseSamples == null || noiseSamples.length == 0) {
            return MAX_SENSITIVITY;
        }
        int limit = Math.min(CALIBRATION_SAMPLE_COUNT, noiseSamples.length);
        double average = 0.0D;
        for (int i = 0; i < limit; i++) {
            average += Math.max(0.0D, noiseSamples[i]);
        }
        average /= limit;
        return Math.max(MIN_SENSITIVITY, Math.min(MAX_SENSITIVITY, average * CALIBRATION_MARGIN));
    }

    public double adjustForSpeech(double ambientNoiseLevel, double speechPeakLevel) {
        double base = adjustSensitivity(ambientNoiseLevel);
        double speechBoost = Math.max(0.0D, Math.min(0.3D, speechPeakLevel * 0.2D));
        return Math.max(MIN_SENSITIVITY, Math.min(MAX_SENSITIVITY, base + speechBoost));
    }
}
