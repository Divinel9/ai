package dev.aicompanion.mod.voice;

import java.util.List;

public final class VoiceVolumeNormalizer {
    public NormalizedLevels normalize(List<Double> samples, double targetLevel) {
        if (samples == null || samples.isEmpty()) {
            return new NormalizedLevels(List.of(), targetLevel, 0.0D);
        }
        double average = samples.stream().mapToDouble(Double::doubleValue).average().orElse(0.0D);
        double gain = average <= 0.0D ? 1.0D : targetLevel / average;
        List<Double> normalized = samples.stream()
            .map(sample -> Math.max(0.05D, Math.min(1.5D, sample * gain)))
            .toList();
        return new NormalizedLevels(normalized, targetLevel, gain);
    }

    public record NormalizedLevels(List<Double> levels, double targetLevel, double appliedGain) {
    }
}
