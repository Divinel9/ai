package dev.aicompanion.mod.voice;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import java.util.Locale;

public final class VoiceSubtitleGenerator {
    public SubtitleCue generate(String speaker, String text, EmotionState emotion, int pauseMillis) {
        String resolvedSpeaker = speaker == null || speaker.isBlank() ? "companion" : speaker.trim();
        String normalized = text == null ? "" : text.trim().replaceAll("\\s+", " ");
        EmotionState resolvedEmotion = emotion == null ? EmotionState.CALM : emotion;
        int durationMillis = Math.max(900, (normalized.length() * 55) + Math.max(0, pauseMillis));
        String key = "subtitle:" + resolvedSpeaker.toLowerCase(Locale.ROOT) + ":" + resolvedEmotion.name().toLowerCase(Locale.ROOT);
        return new SubtitleCue(key, resolvedSpeaker, normalized, durationMillis);
    }

    public record SubtitleCue(String key, String speaker, String text, int durationMillis) {
    }
}
