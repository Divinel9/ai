package dev.aicompanion.mod.voice;

public final class VoiceShoutMode {
    public VoiceMode apply(String text, boolean emergency) {
        double volume = emergency ? 1.35D : 1.1D;
        String formatted = (text == null ? "" : text.trim()) + "|voice:mode=shout";
        return new VoiceMode(formatted, volume, emergency);
    }

    public record VoiceMode(String text, double volume, boolean emergency) {
    }
}
