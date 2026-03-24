package dev.aicompanion.mod.voice;

public final class VoiceBreathSimulator {
    public BreathPlan simulate(String text, double exertion, boolean whisperMode) {
        String resolved = text == null ? "" : text.trim();
        int pauseMillis = whisperMode ? 260 : exertion >= 0.7D ? 180 : 120;
        String marker = whisperMode ? "breath:soft" : exertion >= 0.7D ? "breath:heavy" : "breath:steady";
        String output = resolved.isBlank() ? marker : marker + "|" + resolved;
        return new BreathPlan(output, pauseMillis, marker);
    }

    public record BreathPlan(String text, int pauseMillis, String marker) {
    }
}
