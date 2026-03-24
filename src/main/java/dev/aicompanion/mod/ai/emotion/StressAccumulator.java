package dev.aicompanion.mod.ai.emotion;

import java.util.LinkedHashMap;
import java.util.Map;

public final class StressAccumulator {
    static final double MAX_STRESS = 100.0D;
    static final double COMBAT_STRESS_PER_HIT = 5.0D;
    static final double DANGER_STRESS_RATE = 0.5D;
    static final double STRESS_DECAY_RATE = 0.1D;
    static final long STRESS_DECAY_START_TICKS = 200L;

    private double stress;
    private final Map<String, Double> sources = new LinkedHashMap<>();

    public void addStress(double amount, String source) {
        double safeAmount = Math.max(0.0D, amount);
        this.stress = Math.min(MAX_STRESS, this.stress + safeAmount);
        this.sources.put(source == null ? "stress.unknown" : source, this.sources.getOrDefault(source == null ? "stress.unknown" : source, 0.0D) + safeAmount);
    }

    public void decayStress(long peacefulTicks) {
        if (peacefulTicks < STRESS_DECAY_START_TICKS) {
            return;
        }
        this.stress = Math.max(0.0D, this.stress - ((peacefulTicks - STRESS_DECAY_START_TICKS) * STRESS_DECAY_RATE));
    }

    public double getStress() {
        return this.stress;
    }

    public Map<String, Double> getSources() {
        return Map.copyOf(this.sources);
    }

    public void setStress(double stress) {
        this.stress = Math.max(0.0D, Math.min(MAX_STRESS, stress));
    }
}
