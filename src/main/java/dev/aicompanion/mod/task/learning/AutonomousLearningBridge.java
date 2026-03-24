package dev.aicompanion.mod.task.learning;

import dev.aicompanion.mod.observation.ObservationManager;
import dev.aicompanion.mod.task.CompanionTask;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public final class AutonomousLearningBridge {
    public CompanionTask chooseBest(List<CompanionTask> candidates, LearningBasedDecider decider) {
        return decider == null ? null : decider.decide(candidates);
    }

    public CompanionTask chooseBest(List<CompanionTask> candidates, ObservationManager observationManager, LearningEngine engine) {
        if (engine == null) {
            return null;
        }
        List<CompanionTask> safeCandidates = candidates == null ? List.of() : candidates.stream()
            .filter(task -> task != null && task.actionId() != null && !task.actionId().isBlank())
            .toList();
        if (safeCandidates.isEmpty()) {
            return null;
        }
        CompanionTask learned = safeCandidates.stream()
            .max(Comparator.comparingDouble(task -> adjustedScore(task, engine, observationManager)))
            .orElse(null);
        CompanionTask fallback = chooseBest(safeCandidates, engine.decider());
        if (learned == null) {
            return fallback;
        }
        if (fallback == null) {
            return learned;
        }
        double learnedScore = adjustedScore(learned, engine, observationManager);
        double fallbackScore = adjustedScore(fallback, engine, observationManager);
        return learnedScore >= fallbackScore ? learned : fallback;
    }

    public String emitBridgeStatus(CompanionTask chosen, ObservationManager observationManager) {
        int observationEvents = observationManager == null
            ? 0
            : observationManager.stats().getStats().values().stream().mapToInt(Integer::intValue).sum();
        double pressure = observationManager == null ? 0.0D : observationManager.dangerPressure();
        String recent = observationManager == null
            ? "none"
            : observationManager.recentSignals(1).stream().findFirst().map(AutonomousLearningBridge::recentKey).orElse("none");
        String actionId = chosen == null || chosen.actionId() == null || chosen.actionId().isBlank()
            ? "none"
            : chosen.actionId();
        return "learning:autonomy:chosen="
            + actionId
            + ":observation_events="
            + observationEvents
            + ":pressure="
            + String.valueOf((int) Math.round(pressure * 100.0D))
            + ":recent="
            + recent;
    }

    private static double adjustedScore(CompanionTask task, LearningEngine engine, ObservationManager observationManager) {
        if (task == null || engine == null) {
            return Double.NEGATIVE_INFINITY;
        }
        return engine.actionScoreAdjustment(task.actionId()) + observationBias(task.actionId(), observationManager);
    }

    private static double observationBias(String actionId, ObservationManager observationManager) {
        if (actionId == null || actionId.isBlank() || observationManager == null) {
            return 0.0D;
        }
        String normalized = actionId.toLowerCase(Locale.ROOT);
        double pressure = observationManager.dangerPressure();
        if (pressure <= 0.0D) {
            return 0.0D;
        }
        if (isSafetyAction(normalized)) {
            return pressure * 0.45D;
        }
        if (isRiskyAction(normalized)) {
            return -pressure * 0.40D;
        }
        return pressure >= 0.7D && normalized.contains("gather") ? -pressure * 0.18D : 0.0D;
    }

    private static boolean isSafetyAction(String normalized) {
        return normalized.contains("observe")
            || normalized.contains("recover")
            || normalized.contains("follow")
            || normalized.contains("protect")
            || normalized.contains("combat")
            || normalized.contains("guard");
    }

    private static boolean isRiskyAction(String normalized) {
        return normalized.contains("explore")
            || normalized.contains("build")
            || normalized.contains("dig")
            || normalized.contains("mine");
    }

    private static String recentKey(String signal) {
        if (signal == null || signal.isBlank()) {
            return "none";
        }
        String[] parts = signal.split(":");
        if (parts.length < 2) {
            return signal.toLowerCase(Locale.ROOT);
        }
        return (parts[0] + "_" + parts[1]).toLowerCase(Locale.ROOT).replace('=', '_');
    }
}
