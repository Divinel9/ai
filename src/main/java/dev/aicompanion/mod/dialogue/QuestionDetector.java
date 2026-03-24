package dev.aicompanion.mod.dialogue;

import java.util.Locale;
import java.util.Optional;

public final class QuestionDetector {
    private static final String[] QUESTION_ENDINGS = {"?", "뭐야", "뭐야?", "얼마야", "얼마야?", "어디야",
        "어디야?", "있어?", "없어?", "할까", "할까?", "줄까", "줄까?"};
    private static final String[] TOPIC_PREFIXES = {"뭐 ", "어디 ", "몇 ", "왜 ", "누가 ", "언제 ", "어떻게 "};

    private QuestionDetector() {
    }

    public static boolean isQuestion(String text) {
        String normalized = text == null ? "" : text.trim().toLowerCase(Locale.ROOT);
        if (normalized.isBlank()) return false;
        for (String ending : QUESTION_ENDINGS) {
            if (normalized.endsWith(ending)) return true;
        }
        return false;
    }

    public static Optional<String> extractQuestionTopic(String text) {
        String normalized = text == null ? "" : text.trim().toLowerCase(Locale.ROOT);
        if (!isQuestion(normalized)) return Optional.empty();
        for (String prefix : TOPIC_PREFIXES) {
            if (normalized.startsWith(prefix)) {
                String topic = normalized.substring(prefix.length()).replaceAll("[?？]", "").trim();
                return topic.isBlank() ? Optional.empty() : Optional.of(topic);
            }
        }
        String cleaned = normalized.replaceAll("[?？]", "").trim();
        return cleaned.isBlank() ? Optional.empty() : Optional.of(cleaned);
    }
}
