package dev.aicompanion.mod.task.learning;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public final class BlockInteractionLearner {
    public static final int BLOCK_LEARNING_MIN_SAMPLES = 3;
    private final Map<String, int[]> interactionOutcomes = new HashMap<>();

    public void recordBlockInteraction(String blockType, String action, boolean success) {
        String key = key(blockType, action);
        if (key.isBlank()) {
            return;
        }
        int[] counts = this.interactionOutcomes.computeIfAbsent(key, ignored -> new int[2]);
        counts[success ? 0 : 1]++;
    }

    public float getSuccessRate(String blockType, String action) {
        int[] counts = this.interactionOutcomes.get(key(blockType, action));
        if (counts == null) {
            return 0.0f;
        }
        int total = counts[0] + counts[1];
        if (total < BLOCK_LEARNING_MIN_SAMPLES) {
            return 0.0f;
        }
        return counts[0] / (float) total;
    }

    private static String key(String blockType, String action) {
        String normalizedBlock = normalize(blockType);
        String normalizedAction = normalize(action);
        if (normalizedBlock.isBlank() || normalizedAction.isBlank()) {
            return "";
        }
        return normalizedBlock + ":" + normalizedAction;
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }
}
