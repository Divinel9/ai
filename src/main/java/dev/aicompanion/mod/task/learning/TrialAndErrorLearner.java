package dev.aicompanion.mod.task.learning;

public final class TrialAndErrorLearner {
    public static final double EXPLORATION_RATE = 0.2D;
    public static final double EXPLOITATION_THRESHOLD = 0.7D;
    public static final int MAX_TRIALS_PER_SITUATION = 5;
    public static final int TRIAL_MAX_ATTEMPTS = 5;
    private static final double SUCCESS_GAIN = 0.06D;
    private static final double FAILURE_FLOOR = 0.01D;
    private final java.util.Map<String, java.util.Map<String, int[]>> situationOutcomes = new java.util.LinkedHashMap<>();

    public float learnFromTrial(String skillName, boolean success, int attemptNumber) {
        if (skillName == null || skillName.isBlank()) {
            return (float) 0.0D;
        }
        int safeAttempt = Math.max(1, Math.min(TRIAL_MAX_ATTEMPTS, attemptNumber));
        if (success) {
            return (float) (SUCCESS_GAIN / safeAttempt);
        }
        return (float) Math.max(FAILURE_FLOOR, 0.03D / safeAttempt);
    }

    public void recordTrial(String situation, String action, boolean success) {
        if (situation == null || situation.isBlank() || action == null || action.isBlank()) {
            return;
        }
        int[] counts = this.situationOutcomes
            .computeIfAbsent(situation, ignored -> new java.util.LinkedHashMap<>())
            .computeIfAbsent(action, ignored -> new int[2]);
        counts[success ? 0 : 1]++;
    }

    public String chooseAction(String situation) {
        java.util.Map<String, int[]> actions = this.situationOutcomes.getOrDefault(situation, java.util.Map.of());
        if (actions.isEmpty()) {
            return "";
        }
        int totalTrials = actions.values().stream().mapToInt(counts -> counts[0] + counts[1]).sum();
        if (totalTrials < MAX_TRIALS_PER_SITUATION) {
            return actions.entrySet().stream()
                .min(java.util.Comparator.comparingInt(entry -> entry.getValue()[0] + entry.getValue()[1]))
                .map(java.util.Map.Entry::getKey)
                .orElse("");
        }
        return actions.entrySet().stream()
            .filter(entry -> successRate(entry.getValue()) >= EXPLOITATION_THRESHOLD)
            .max(java.util.Comparator.comparingDouble(entry -> successRate(entry.getValue())))
            .map(java.util.Map.Entry::getKey)
            .orElse("");
    }

    private double successRate(int[] counts) {
        int total = counts[0] + counts[1];
        return total <= 0 ? 0.0D : counts[0] / (double) total;
    }
}
