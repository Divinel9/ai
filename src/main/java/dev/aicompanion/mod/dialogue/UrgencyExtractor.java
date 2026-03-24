package dev.aicompanion.mod.dialogue;

import java.util.List;
import java.util.Locale;

public final class UrgencyExtractor {
    static final int URGENCY_CRITICAL = 3;
    static final int URGENCY_HIGH = 2;
    static final int URGENCY_NORMAL = 1;
    static final int URGENCY_LOW = 0;
    static final int PRIORITY_IMMEDIATE = 0;
    static final int PRIORITY_HIGH = 1;
    static final int PRIORITY_NORMAL = 5;
    static final int PRIORITY_LOW = 10;
    private UrgencyExtractor() {
    }

    public static UrgencyLevel extract(String text) {
        String normalized = text == null ? "" : text.toLowerCase(Locale.ROOT);
        if (containsAny(normalized, RegistryLexicon.getHighUrgencyKeywords())) {
            return UrgencyLevel.HIGH;
        }
        if (containsAny(normalized, RegistryLexicon.getLowUrgencyKeywords())) {
            return UrgencyLevel.LOW;
        }
        return UrgencyLevel.NORMAL;
    }

    private static boolean containsAny(String text, List<String> keywords) {
        if (text.isBlank() || keywords == null || keywords.isEmpty()) {
            return false;
        }
        for (String keyword : keywords) {
            if (keyword != null && !keyword.isBlank() && text.contains(keyword.toLowerCase(Locale.ROOT))) {
                return true;
            }
        }
        return false;
    }

    public static int inferUrgency(String playerMessage) {
        String normalized = playerMessage == null ? "" : playerMessage.toLowerCase(Locale.ROOT);
        if (RegistryLexicon.matchesUrgencyCritical(normalized)) {
            return URGENCY_CRITICAL;
        }
        if (RegistryLexicon.matchesUrgencyHigh(normalized)) {
            return URGENCY_HIGH;
        }
        if (RegistryLexicon.matchesUrgencyLow(normalized)) {
            return URGENCY_LOW;
        }
        return URGENCY_NORMAL;
    }

    public static int getExecutionPriority(int urgencyLevel) {
        return switch (urgencyLevel) {
            case URGENCY_CRITICAL -> PRIORITY_IMMEDIATE;
            case URGENCY_HIGH -> PRIORITY_HIGH;
            case URGENCY_LOW -> PRIORITY_LOW;
            default -> PRIORITY_NORMAL;
        };
    }
}
