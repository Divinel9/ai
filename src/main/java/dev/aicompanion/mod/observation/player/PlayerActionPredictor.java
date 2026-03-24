package dev.aicompanion.mod.observation.player;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.entity.player.PlayerEntity;

public final class PlayerActionPredictor {
    public static final int PREDICTION_HISTORY_SIZE = 10;

    public ActionPrediction predictNext(PlayerEntity player, List<String> recentActions) {
        if (recentActions == null || recentActions.isEmpty()) {
            return new ActionPrediction("idle", 0.0F);
        }
        List<String> trimmed = recentActions.stream()
            .filter(action -> action != null && !action.isBlank())
            .map(action -> action.toLowerCase(Locale.ROOT).trim())
            .limit(PREDICTION_HISTORY_SIZE)
            .toList();
        if (trimmed.isEmpty()) {
            return new ActionPrediction("idle", 0.0F);
        }
        String last = trimmed.getLast();
        if (trimmed.size() >= 2 && last.equals(trimmed.get(trimmed.size() - 2))) {
            return new ActionPrediction(last, 0.9F);
        }
        Map<String, Integer> counts = new HashMap<>();
        for (String action : trimmed) {
            counts.merge(action, 1, Integer::sum);
        }
        String best = counts.entrySet().stream()
            .max(Map.Entry.<String, Integer>comparingByValue().thenComparing(Map.Entry::getKey))
            .map(Map.Entry::getKey)
            .orElse(last);
        float confidence = Math.min(1.0F, counts.getOrDefault(best, 0) / (float) trimmed.size());
        return new ActionPrediction(best, confidence);
    }

    public record ActionPrediction(String action, float confidence) {
        public ActionPrediction {
            action = action == null || action.isBlank() ? "idle" : action;
            confidence = Math.max(0.0F, Math.min(1.0F, confidence));
        }
    }
}
