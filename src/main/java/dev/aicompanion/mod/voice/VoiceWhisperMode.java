package dev.aicompanion.mod.voice;

public final class VoiceWhisperMode {
    public VoiceMode apply(String text, boolean stealthNeeded) {
        double volume = stealthNeeded ? 0.35D : 0.7D;
        String formatted = (text == null ? "" : text.trim()) + "|voice:mode=whisper";
        return new VoiceMode(formatted, volume, stealthNeeded);
    }

    public record VoiceMode(String text, double volume, boolean stealth) {
    }
}
