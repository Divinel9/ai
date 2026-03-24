package dev.aicompanion.mod.task.learning;

import java.util.Comparator;
import java.util.Deque;
import java.util.LinkedList;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public final class ActionSequenceLearner {
    static final int SEQUENCE_MAX_LENGTH = 10;
    static final int MIN_OCCURRENCES_FOR_PATTERN = 3;
    static final double SUCCESS_RATE_THRESHOLD = 0.7D;
    private final Map<String, Map<String, int[]>> sequenceResults = new HashMap<>();
    private final Deque<String> recentActions = new LinkedList<>();

    public void recordSequence(String actionA, String actionB, boolean success) {
        if (actionA == null || actionA.isBlank() || actionB == null || actionB.isBlank()) {
            return;
        }
        int[] counts = this.sequenceResults
            .computeIfAbsent(actionA, ignored -> new HashMap<>())
            .computeIfAbsent(actionB, ignored -> new int[2]);
        counts[success ? 0 : 1]++;
        rememberAction(actionA);
        rememberAction(actionB);
    }

    public void recordOutcome(ActionOutcome outcome) {
        if (outcome == null || outcome.actionId().isBlank()) {
            return;
        }
        String previous = this.recentActions.peekLast();
        if (previous != null && !previous.equals(outcome.actionId())) {
            recordSequence(previous, outcome.actionId(), outcome.success());
            return;
        }
        rememberAction(outcome.actionId());
    }

    public Optional<String> getBestFollowUp(String actionA) {
        Map<String, int[]> followUps = this.sequenceResults.get(actionA);
        if (followUps == null || followUps.isEmpty()) {
            return Optional.empty();
        }
        return followUps.entrySet().stream()
            .filter(entry -> entry.getValue()[0] + entry.getValue()[1] >= MIN_OCCURRENCES_FOR_PATTERN)
            .filter(entry -> successRate(entry.getValue()) >= SUCCESS_RATE_THRESHOLD)
            .max(Comparator.<Map.Entry<String, int[]>>comparingDouble(entry -> successRate(entry.getValue()))
                .thenComparingInt(entry -> total(entry.getValue())))
            .map(Map.Entry::getKey);
    }

    public java.util.List<String> getBestSequence(String taskType) {
        if (taskType == null || taskType.isBlank()) {
            return java.util.List.of();
        }
        java.util.List<String> sequence = new java.util.ArrayList<>();
        java.util.Set<String> visited = new java.util.LinkedHashSet<>();
        String current = taskType;
        while (current != null && visited.size() < SEQUENCE_MAX_LENGTH) {
            Optional<String> followUp = getBestFollowUp(current);
            if (followUp.isEmpty() || !visited.add(followUp.get())) {
                break;
            }
            sequence.add(followUp.get());
            current = followUp.get();
        }
        return java.util.List.copyOf(sequence);
    }

    public double successRate(String actionA, String actionB) {
        Map<String, int[]> followUps = this.sequenceResults.get(actionA);
        if (followUps == null) {
            return 0.0D;
        }
        return successRate(followUps.get(actionB));
    }

    private void rememberAction(String actionId) {
        if (actionId == null || actionId.isBlank()) {
            return;
        }
        this.recentActions.addLast(actionId);
        while (this.recentActions.size() > SEQUENCE_MAX_LENGTH) {
            this.recentActions.removeFirst();
        }
    }

    private static double successRate(int[] counts) {
        if (counts == null) {
            return 0.0D;
        }
        int total = counts[0] + counts[1];
        return total <= 0 ? 0.0D : (double) counts[0] / total;
    }

    private static int total(int[] counts) {
        return counts == null ? 0 : counts[0] + counts[1];
    }
}
