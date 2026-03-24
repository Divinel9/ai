package dev.aicompanion.mod.task.learning;

import java.util.Comparator;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

public final class PlayerPatternTracker {
    static final int TIME_BUCKET_SIZE = 3000;
    static final int PATTERN_BUFFER_SIZE = 100;
    static final int TRACK_INTERVAL_TICKS = 5;
    static final int MAX_TRACKED_PATTERNS = 30;
    private final Map<Integer, Map<String, Integer>> bucketActions = new HashMap<>();
    private final ArrayDeque<String> recentActions = new ArrayDeque<>();
    private final Map<String, Integer> transitionCounts = new LinkedHashMap<>();

    public void recordPlayerAction(String action, long timeOfDay) {
        String normalizedAction = normalize(action);
        if (normalizedAction.isBlank()) {
            return;
        }
        int bucket = (int) (Math.floorMod(timeOfDay, 24000L) / TIME_BUCKET_SIZE);
        this.bucketActions.computeIfAbsent(bucket, ignored -> new HashMap<>()).merge(normalizedAction, 1, Integer::sum);
        if (!this.recentActions.isEmpty()) {
            String previous = this.recentActions.peekLast();
            this.transitionCounts.merge(previous + "->" + normalizedAction, 1, Integer::sum);
            trimTransitions();
        }
        this.recentActions.addLast(normalizedAction);
        while (this.recentActions.size() > PATTERN_BUFFER_SIZE) {
            this.recentActions.removeFirst();
        }
    }

    public Optional<String> predictPlayerAction(long timeOfDay) {
        int bucket = (int) (Math.floorMod(timeOfDay, 24000L) / TIME_BUCKET_SIZE);
        return this.bucketActions.getOrDefault(bucket, Map.of()).entrySet().stream()
            .max(Map.Entry.<String, Integer>comparingByValue().thenComparing(Map.Entry.<String, Integer>comparingByKey().reversed()))
            .map(Map.Entry::getKey);
    }

    public List<String> commonTransitions(int limit) {
        if (limit <= 0 || this.transitionCounts.isEmpty()) {
            return List.of();
        }
        return this.transitionCounts.entrySet().stream()
            .sorted(Map.Entry.<String, Integer>comparingByValue(Comparator.reverseOrder()))
            .limit(limit)
            .map(Map.Entry::getKey)
            .toList();
    }

    private void trimTransitions() {
        while (this.transitionCounts.size() > MAX_TRACKED_PATTERNS) {
            String firstKey = this.transitionCounts.keySet().iterator().next();
            this.transitionCounts.remove(firstKey);
        }
    }

    private static String normalize(String action) {
        return action == null ? "" : action.trim().toLowerCase(Locale.ROOT);
    }
}
