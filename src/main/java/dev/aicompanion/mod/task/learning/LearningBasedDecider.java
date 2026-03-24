package dev.aicompanion.mod.task.learning;

import dev.aicompanion.mod.task.CompanionTask;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class LearningBasedDecider {
    static final double EXPLORATION_RATE = 0.15D;
    static final double DECISION_CONFIDENCE_MIN = 0.4D;
    static final boolean FALLBACK_TO_DEFAULT = true;
    static final boolean SAFE_CAST_LOG_FAILURES = true;
    static final boolean CAST_FAILURE_DEFAULT_NULL = true;
    private static final Logger LOGGER = Logger.getLogger(LearningBasedDecider.class.getName());
    private final TaskSuccessTracker tracker;
    private final RewardReinforcer reinforcer;
    private final LearningEngine engine;
    private final SafetyLearningTracker safetyTracker;
    private final EnvironmentalLearningTracker environmentalTracker;
    private final Random random;

    public LearningBasedDecider(TaskSuccessTracker tracker, Random random) {
        this(tracker, new RewardReinforcer(), null, new SafetyLearningTracker(), new EnvironmentalLearningTracker(), random);
    }

    public LearningBasedDecider(TaskSuccessTracker tracker, RewardReinforcer reinforcer, Random random) {
        this(tracker, reinforcer, null, new SafetyLearningTracker(), new EnvironmentalLearningTracker(), random);
    }

    public LearningBasedDecider(
        TaskSuccessTracker tracker,
        RewardReinforcer reinforcer,
        LearningEngine engine,
        SafetyLearningTracker safetyTracker,
        EnvironmentalLearningTracker environmentalTracker,
        Random random
    ) {
        this.tracker = tracker == null ? new TaskSuccessTracker() : tracker;
        this.reinforcer = reinforcer == null ? new RewardReinforcer() : reinforcer;
        this.engine = engine;
        this.safetyTracker = safetyTracker == null ? new SafetyLearningTracker() : safetyTracker;
        this.environmentalTracker = environmentalTracker == null ? new EnvironmentalLearningTracker() : environmentalTracker;
        this.random = random == null ? new Random(0L) : random;
    }

    public String decideBestAction(List<String> candidates) {
        return decideBestAction(candidates, "", "", "", "");
    }

    public String decideBestAction(List<String> candidates, String biome, String weather, String time, String incidentType) {
        List<String> safeCandidates = safeActions(candidates);
        if (safeCandidates.isEmpty()) {
            return null;
        }
        if (this.random.nextDouble() < EXPLORATION_RATE) {
            return safeCandidates.get(this.random.nextInt(safeCandidates.size()));
        }
        String best = safeCandidates.stream()
            .max(Comparator.comparingDouble(actionId -> scoreAction(actionId, biome, weather, time, incidentType)))
            .orElse(safeCandidates.get(0));
        if (decisionConfidence(best, biome, weather, time, incidentType) < DECISION_CONFIDENCE_MIN && FALLBACK_TO_DEFAULT) {
            return safeCandidates.get(0);
        }
        return best;
    }

    public CompanionTask decide(List<CompanionTask> candidates) {
        return decide(candidates, "", "", "", "");
    }

    public CompanionTask decide(List<CompanionTask> candidates, String biome, String weather, String time, String incidentType) {
        List<CompanionTask> safeCandidates = safeTasks(candidates);
        if (safeCandidates.isEmpty()) {
            return null;
        }
        if (this.random.nextDouble() < EXPLORATION_RATE) {
            return safeCandidates.get(this.random.nextInt(safeCandidates.size()));
        }
        CompanionTask best = safeCandidates.stream()
            .max(Comparator.comparingDouble(task -> scoreAction(task.actionId(), biome, weather, time, incidentType)))
            .orElse(safeCandidates.get(0));
        if (decisionConfidence(best == null ? "" : best.actionId(), biome, weather, time, incidentType) < DECISION_CONFIDENCE_MIN && FALLBACK_TO_DEFAULT) {
            return safeCandidates.get(0);
        }
        return best;
    }

    public double decisionConfidence(String actionId, String biome, String weather, String time, String incidentType) {
        return Math.max(0.0D, Math.min(1.0D, scoreAction(actionId, biome, weather, time, incidentType)));
    }

    private List<String> safeActions(List<?> candidates) {
        if (candidates == null || candidates.isEmpty()) {
            return List.of();
        }
        List<String> safe = new ArrayList<>();
        for (Object candidate : candidates) {
            String action = safeCast(candidate, String.class);
            if (action != null && !action.isBlank()) {
                safe.add(action);
            }
        }
        return List.copyOf(safe);
    }

    private List<CompanionTask> safeTasks(List<?> candidates) {
        if (candidates == null || candidates.isEmpty()) {
            return List.of();
        }
        List<CompanionTask> safe = new ArrayList<>();
        for (Object candidate : candidates) {
            CompanionTask task = safeCast(candidate, CompanionTask.class);
            if (task != null && task.actionId() != null && !task.actionId().isBlank()) {
                safe.add(task);
            }
        }
        return List.copyOf(safe);
    }

    private double scoreAction(String actionId, String biome, String weather, String time, String incidentType) {
        if (actionId == null || actionId.isBlank()) {
            return 0.0D;
        }
        double trackerScore = this.tracker.getSuccessRate(actionId) * this.reinforcer.getWeight(actionId);
        double engineScore = this.engine == null ? 0.0D : this.engine.actionScoreAdjustment(actionId);
        double confidenceScore = this.engine == null ? 0.0D : this.engine.domainConfidence(new AlternativeExplorer().extractCategory(actionId));
        double safetyScore = safetyBias(actionId, incidentType);
        double environmentScore = this.environmentalTracker.actionBias(biome, weather, time, actionId);
        return trackerScore + (engineScore * 0.5D) + (confidenceScore * 0.25D) + safetyScore + environmentScore;
    }

    private double safetyBias(String actionId, String incidentType) {
        String recommended = this.safetyTracker.recommendStrategy(incidentType);
        if (recommended.isBlank() || actionId == null || actionId.isBlank()) {
            return 0.0D;
        }
        String normalizedAction = actionId.toLowerCase(java.util.Locale.ROOT);
        if (normalizedAction.contains(recommended)) {
            return 0.25D;
        }
        if (!incidentType.isBlank() && normalizedAction.contains(incidentType.toLowerCase(java.util.Locale.ROOT))) {
            return -0.1D;
        }
        return 0.0D;
    }

    private <T> T safeCast(Object candidate, Class<T> type) {
        if (candidate == null || type == null) {
            return null;
        }
        if (type.isInstance(candidate)) {
            return type.cast(candidate);
        }
        if (SAFE_CAST_LOG_FAILURES) {
            LOGGER.log(
                Level.FINE,
                "learning.safe_cast_failed source={0} target={1}",
                new Object[]{candidate.getClass().getName(), type.getName()}
            );
        }
        return CAST_FAILURE_DEFAULT_NULL ? null : type.cast(candidate);
    }
}
