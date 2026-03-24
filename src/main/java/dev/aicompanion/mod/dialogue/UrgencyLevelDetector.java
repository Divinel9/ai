package dev.aicompanion.mod.dialogue;

import java.util.Locale;

public final class UrgencyLevelDetector {
    private static final String[] HIGH_KEYWORDS = {"빨리", "급해", "서둘러", "어서", "지금 당장", "빨리!"};
    private static final String[] LOW_KEYWORDS = {"천천히", "느긋하게", "나중에", "여유있게", "급하지 않아"};

    private UrgencyLevelDetector() {
    }

    public static UrgencyLevel detect(String text) {
        String normalized = text == null ? "" : text.toLowerCase(Locale.ROOT);
        if (normalized.isBlank()) return UrgencyLevel.NORMAL;
        for (String keyword : HIGH_KEYWORDS) {
            if (normalized.contains(keyword)) return UrgencyLevel.HIGH;
        }
        for (String keyword : LOW_KEYWORDS) {
            if (normalized.contains(keyword)) return UrgencyLevel.LOW;
        }
        return UrgencyLevel.NORMAL;
    }

    public static String detectStatus(String text) {
        return "urgency:" + detect(text).name().toLowerCase(Locale.ROOT);
    }
}
