package dev.aicompanion.mod.task.learning;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

public final class LearningEventHistory {
    public static final int EVENT_HISTORY_MAX = 200;
    private final List<LearningEvent> events = new ArrayList<>();

    public void recordEvent(LearningEvent event) {
        if (event == null || normalize(event.skillName()).isBlank()) {
            return;
        }
        this.events.add(event.normalized());
        int overflow = this.events.size() - EVENT_HISTORY_MAX;
        if (overflow > 0) {
            this.events.subList(0, overflow).clear();
        }
    }

    public List<LearningEvent> getEvents(String skillName, int limit) {
        String normalizedSkill = normalize(skillName);
        if (normalizedSkill.isBlank() || limit <= 0) {
            return List.of();
        }
        List<LearningEvent> filtered = this.events.stream()
            .filter(event -> normalizedSkill.equals(event.skillName()))
            .collect(Collectors.toCollection(ArrayList::new));
        Collections.reverse(filtered);
        return filtered.stream()
            .limit(limit)
            .collect(Collectors.toUnmodifiableList());
    }

    public List<LearningEvent> snapshot() {
        return List.copyOf(this.events);
    }

    public void restore(List<LearningEvent> restoredEvents) {
        this.events.clear();
        if (restoredEvents == null || restoredEvents.isEmpty()) {
            return;
        }
        int startIndex = Math.max(0, restoredEvents.size() - EVENT_HISTORY_MAX);
        for (int i = startIndex; i < restoredEvents.size(); i++) {
            LearningEvent event = restoredEvents.get(i);
            if (event != null && !normalize(event.skillName()).isBlank()) {
                this.events.add(event.normalized());
            }
        }
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }

    public record LearningEvent(String skillName, String method, float levelGain, long gameTime, String statusCode) {
        public LearningEvent normalized() {
            return new LearningEvent(
                normalize(skillName),
                normalize(method),
                Math.max(0.0f, levelGain),
                Math.max(0L, gameTime),
                statusCode == null ? "" : statusCode
            );
        }
    }
}
