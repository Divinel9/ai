package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.memory.MemoryEvent;
import dev.aicompanion.mod.memory.MemoryEventType;
import dev.aicompanion.mod.memory.MemorySystem;
import java.util.Locale;
import java.util.Optional;

public final class PreciseAnswerGenerator {
    static final String STATUS_ANSWER_STAT = "dialogue:answer:stat";
    private static final String STATUS_ANSWER_MEMORY = "answer.memory:";
    private static final String STATUS_ANSWER_QUANTITY = "dialogue:answer:quantity:";
    private static final String UNKNOWN_SUBJECT = "unknown";
    public static final int MEMORY_SEARCH_DEPTH = 20;
    public static final double ANSWER_CONFIDENCE_THRESHOLD = 0.5D;
    public static final String UNCERTAIN_RESPONSE_CODE = "answer.uncertain";
    public static final String PARTIAL_RESPONSE_CODE = "answer.partial";

    public String generateStatAnswer(String statType, float value) {
        String type = sanitizeKey(statType);
        return STATUS_ANSWER_STAT + ":" + type + "=" + String.format(Locale.ROOT, "%.1f", value);
    }

    public String answerFromMemory(String question, MemorySystem memory) {
        if (memory == null) {
            return UNCERTAIN_RESPONSE_CODE;
        }
        MemoryEvent event = memory.findRecentEvents(MemoryEventType.OBSERVATION, MEMORY_SEARCH_DEPTH).stream().findFirst().orElse(null);
        if (event == null) {
            return UNCERTAIN_RESPONSE_CODE;
        }
        return STATUS_ANSWER_MEMORY + sanitizeSummary(event.summary());
    }

    public Optional<String> answerFromTeaching(String question, MemorySystem memory) {
        if (memory == null) {
            return Optional.empty();
        }
        String normalizedQuestion = sanitizeKey(question);
        return memory.findTeachings(normalizedQuestion).stream()
            .findFirst()
            .map(MemoryEvent::summary)
            .map(summary -> STATUS_ANSWER_MEMORY + sanitizeSummary(summary));
    }

    public String generateUncertainResponse(double confidence) {
        return confidence >= ANSWER_CONFIDENCE_THRESHOLD ? PARTIAL_RESPONSE_CODE : UNCERTAIN_RESPONSE_CODE;
    }

    public String generateQuantifiedAnswer(String subject, int amount) {
        return STATUS_ANSWER_QUANTITY + sanitizeKey(subject) + "=" + amount;
    }

    private static String sanitizeKey(String value) {
        if (value == null || value.isBlank()) {
            return UNKNOWN_SUBJECT;
        }
        return value.trim().toLowerCase(Locale.ROOT).replace(' ', '_');
    }

    private static String sanitizeSummary(String summary) {
        if (summary == null || summary.isBlank()) {
            return UNKNOWN_SUBJECT;
        }
        return summary.trim().replace('|', '/');
    }
}
