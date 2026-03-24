package dev.aicompanion.mod.dialogue;

import java.util.List;

public final class UrgencyParser {
    static final List<String> URGENCY_HIGH_MARKERS = List.of("빨리", "급해", "어서", "빨리!");
    static final float SLOW_SPEED_MULTIPLIER = 0.7F;
    static final List<String> SLOW_MARKERS = List.of("천천히", "느리게", "조심히");

    public Priority parseUrgency(String input) {
        String normalized = input == null ? "" : input.trim();
        return URGENCY_HIGH_MARKERS.stream().anyMatch(normalized::contains) ? Priority.HIGH : Priority.NORMAL;
    }

    public float parseSlowDown(String input) {
        String normalized = input == null ? "" : input.trim();
        return SLOW_MARKERS.stream().anyMatch(normalized::contains) ? SLOW_SPEED_MULTIPLIER : 1.0F;
    }

    public enum Priority {
        HIGH,
        NORMAL
    }
}
