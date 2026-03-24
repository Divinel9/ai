package dev.aicompanion.mod.voice;

import java.util.ArrayDeque;
import java.util.Deque;

public final class MicrophoneSensitivityGate {
    private static final int WINDOW_SIZE = 10;
    private static final double DEFAULT_BACKGROUND_DB = -50.0D;
    static final double AUTO_CALIBRATION_MARGIN_DB = 6.0D;
    static final double BASE_SILENCE_THRESHOLD = 0.02D;
    static final double NOISE_ADJUSTMENT_FACTOR = 1.5D;

    private final double sensitivityOffsetDb;
    private final Deque<Double> recentBackgroundLevels = new ArrayDeque<>();
    private Double manualThresholdDb;
    private boolean autoCalibrated;

    public MicrophoneSensitivityGate(double sensitivityOffsetDb) {
        this.sensitivityOffsetDb = sensitivityOffsetDb;
    }

    public void updateBackgroundLevel(double rmsDb) {
        if (Double.isNaN(rmsDb) || Double.isInfinite(rmsDb)) {
            return;
        }
        this.recentBackgroundLevels.addLast(rmsDb);
        while (this.recentBackgroundLevels.size() > WINDOW_SIZE) {
            this.recentBackgroundLevels.removeFirst();
        }
    }

    public boolean isSignificantInput(double rmsDb) {
        return rmsDb >= getEffectiveThresholdDb();
    }

    public double getAdaptiveThresholdDb() {
        double averageBackground = this.recentBackgroundLevels.isEmpty()
            ? DEFAULT_BACKGROUND_DB
            : this.recentBackgroundLevels.stream().mapToDouble(Double::doubleValue).average().orElse(DEFAULT_BACKGROUND_DB);
        return averageBackground + this.sensitivityOffsetDb;
    }

    public void calibrate(byte[] ambientNoiseSample) {
        double rmsDb = VoiceNoiseFilter.computeRmsDb(ambientNoiseSample);
        this.recentBackgroundLevels.clear();
        this.recentBackgroundLevels.addLast(rmsDb);
        this.autoCalibrated = true;
        this.manualThresholdDb = null;
    }

    public double getEffectiveThresholdDb() {
        if (this.manualThresholdDb != null) {
            return this.manualThresholdDb;
        }
        if (this.autoCalibrated) {
            double background = this.recentBackgroundLevels.stream().mapToDouble(Double::doubleValue).average().orElse(DEFAULT_BACKGROUND_DB);
            return background + this.sensitivityOffsetDb;
        }
        return getAdaptiveThresholdDb();
    }

    public void setManualThreshold(double dbThreshold) {
        this.manualThresholdDb = dbThreshold;
        this.autoCalibrated = false;
    }

    public boolean isAutoCalibrated() {
        return this.autoCalibrated && this.manualThresholdDb == null;
    }

    public double adjustSilenceThreshold(double ambientNoiseLevel) {
        double normalizedNoise = Math.max(0.0D, ambientNoiseLevel);
        return BASE_SILENCE_THRESHOLD + (normalizedNoise * NOISE_ADJUSTMENT_FACTOR);
    }
}
