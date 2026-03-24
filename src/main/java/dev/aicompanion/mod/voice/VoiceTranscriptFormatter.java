package dev.aicompanion.mod.voice;

import java.util.Locale;

public final class VoiceTranscriptFormatter {
    public TranscriptFormat format(String transcript, String locale, boolean subtitleMode) {
        String normalized = transcript == null ? "" : transcript.trim().replaceAll("\\s+", " ");
        if (normalized.isBlank()) {
            return new TranscriptFormat("", 0, false);
        }
        String resolved = "en".equalsIgnoreCase(locale) ? capitalizeAscii(normalized) : normalized;
        if (subtitleMode && !resolved.endsWith(".") && !resolved.endsWith("!") && !resolved.endsWith("?")) {
            resolved = resolved + ".";
        }
        int segmentCount = resolved.split("[.!?]+").length;
        return new TranscriptFormat(resolved, segmentCount, subtitleMode);
    }

    private String capitalizeAscii(String text) {
        if (text.isEmpty()) {
            return text;
        }
        char first = text.charAt(0);
        return Character.toUpperCase(first) + text.substring(1).toLowerCase(Locale.ROOT);
    }

    public record TranscriptFormat(String text, int segmentCount, boolean subtitleMode) {
    }
}
