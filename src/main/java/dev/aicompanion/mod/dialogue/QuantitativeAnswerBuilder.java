package dev.aicompanion.mod.dialogue;

import dev.aicompanion.mod.memory.MemoryEvent;
import dev.aicompanion.mod.memory.MemorySystem;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class QuantitativeAnswerBuilder {
    private static final String QUANTITY_PREFIX = "dialogue:quantity:";
    private static final String HEALTH_REPORT_PREFIX = "dialogue:health_report:";
    private static final String DISTANCE_REPORT_PREFIX = "dialogue:distance_report:";
    private static final String PROGRESS_REPORT_PREFIX = "dialogue:progress_report:";
    private static final String UNKNOWN_ITEM = "unknown";
    private static final Pattern FIRST_NUMBER_PATTERN = Pattern.compile("(\\d+)");

    private QuantitativeAnswerBuilder() {
    }

    public static String buildInventoryCount(String itemId, int count) {
        String normalizedItemId = itemId == null || itemId.isBlank()
            ? UNKNOWN_ITEM
            : itemId.trim().toLowerCase(java.util.Locale.ROOT).replace(' ', '_');
        return QUANTITY_PREFIX + normalizedItemId + ":" + Math.max(0, count);
    }

    public static String buildHealthReport(float health, float maxHealth) {
        return HEALTH_REPORT_PREFIX + formatDecimal(health) + ":" + formatDecimal(maxHealth);
    }

    public static String buildDistanceReport(double distance) {
        return DISTANCE_REPORT_PREFIX + formatDecimal(distance);
    }

    public static String buildProgressReport(int current, int total) {
        return PROGRESS_REPORT_PREFIX + Math.max(0, current) + ":" + Math.max(0, total);
    }

    public static Optional<String> answerQuantityFromTeaching(String topic, MemorySystem memory) {
        if (memory == null) {
            return Optional.empty();
        }
        String normalizedTopic = topic == null ? "" : topic.trim().toLowerCase(java.util.Locale.ROOT);
        return memory.findTeachings(normalizedTopic).stream()
            .map(MemoryEvent::summary)
            .map(QuantitativeAnswerBuilder::extractNumber)
            .flatMap(Optional::stream)
            .findFirst()
            .map(number -> buildInventoryCount(normalizedTopic.isBlank() ? UNKNOWN_ITEM : normalizedTopic, number));
    }

    private static String formatDecimal(double value) {
        return String.format(java.util.Locale.ROOT, "%.1f", value);
    }

    private static Optional<Integer> extractNumber(String summary) {
        if (summary == null || summary.isBlank()) {
            return Optional.empty();
        }
        Matcher matcher = FIRST_NUMBER_PATTERN.matcher(summary);
        if (!matcher.find()) {
            return Optional.empty();
        }
        try {
            return Optional.of(Integer.parseInt(matcher.group(1)));
        } catch (NumberFormatException ignored) {
            return Optional.empty();
        }
    }
}
