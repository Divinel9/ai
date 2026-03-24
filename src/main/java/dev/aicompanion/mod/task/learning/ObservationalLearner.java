package dev.aicompanion.mod.task.learning;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.entity.player.PlayerEntity;

public final class ObservationalLearner {
    public static final double OBSERVATION_RANGE = 16.0D;
    public static final int MIN_OBSERVATIONS = 5;
    public static final double IMITATION_CONFIDENCE_THRESHOLD = 0.7D;
    public static final double OBSERVATION_LEARNING_RATE = 0.03D;
    private final Map<String, Map<String, Integer>> observedActions = new HashMap<>();

    public float learnFromObservation(String skillName, PlayerEntity observedPlayer, String actionType) {
        String playerKey = playerKey(observedPlayer);
        String normalizedSkill = normalize(skillName);
        String normalizedAction = normalize(actionType);
        if (playerKey.isBlank() || normalizedSkill.isBlank() || normalizedAction.isBlank()) {
            return (float) 0.0D;
        }
        this.observedActions.computeIfAbsent(playerKey, ignored -> new HashMap<>()).merge(normalizedAction, 1, Integer::sum);
        double bonus = normalizedAction.equals(normalizedSkill) ? 1.5D : 1.0D;
        if (imitationConfidence(observedPlayer, actionType) >= IMITATION_CONFIDENCE_THRESHOLD) {
            bonus += 0.2D;
        }
        return (float) Math.min(0.15D, OBSERVATION_LEARNING_RATE * bonus);
    }

    public double imitationConfidence(PlayerEntity observedPlayer, String actionType) {
        String playerKey = playerKey(observedPlayer);
        String normalizedAction = normalize(actionType);
        Map<String, Integer> actions = this.observedActions.getOrDefault(playerKey, Map.of());
        int total = actions.values().stream().mapToInt(Integer::intValue).sum();
        if (total < MIN_OBSERVATIONS) {
            return 0.0D;
        }
        return actions.getOrDefault(normalizedAction, 0) / (double) total;
    }

    public String preferredObservedAction(PlayerEntity observedPlayer) {
        String playerKey = playerKey(observedPlayer);
        return this.observedActions.getOrDefault(playerKey, Map.of()).entrySet().stream()
            .max(Map.Entry.comparingByValue())
            .map(Map.Entry::getKey)
            .orElse("");
    }

    private String playerKey(PlayerEntity observedPlayer) {
        if (observedPlayer == null) {
            return "";
        }
        String uuid = normalize(observedPlayer.getUuidAsString());
        return uuid.isBlank() ? "player@" + Integer.toHexString(System.identityHashCode(observedPlayer)) : uuid;
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }
}
