package dev.aicompanion.mod.voice;

import java.util.ArrayDeque;
import java.util.Deque;

public final class VoiceRepeatPreventer {
    private static final int HISTORY_LIMIT = 4;

    private final Deque<String> recentTexts = new ArrayDeque<>();

    public RepeatDecision allow(String text) {
        String normalized = normalize(text);
        long repeats = this.recentTexts.stream().filter(normalized::equals).count();
        boolean shouldSpeak = repeats == 0;
        this.recentTexts.addLast(normalized);
        while (this.recentTexts.size() > HISTORY_LIMIT) {
            this.recentTexts.removeFirst();
        }
        return new RepeatDecision(shouldSpeak, normalized, (int) repeats);
    }

    private String normalize(String text) {
        if (text == null || text.isBlank()) {
            return "";
        }
        return text.trim().toLowerCase();
    }

    public record RepeatDecision(boolean shouldSpeak, String normalizedText, int repeatCount) {
    }
}
