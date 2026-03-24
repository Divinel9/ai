package dev.aicompanion.mod.ai.emotion;

import java.util.List;

public final class EmotionalStabilityIndex {
    static final int STABILITY_WINDOW_SIZE = 20;
    static final double STABILITY_HIGH_THRESHOLD = 0.8D;

    public double calculateStability(List<EmotionState> recentEmotions) {
        if (recentEmotions == null || recentEmotions.isEmpty()) {
            return 1.0D;
        }
        int limit = Math.min(STABILITY_WINDOW_SIZE, recentEmotions.size());
        int transitions = 0;
        EmotionState previous = null;
        for (int i = recentEmotions.size() - limit; i < recentEmotions.size(); i++) {
            EmotionState current = recentEmotions.get(i);
            if (previous != null && previous != current) {
                transitions++;
            }
            previous = current;
        }
        return Math.max(0.0D, Math.min(1.0D, 1.0D - (transitions / (double) Math.max(1, limit - 1))));
    }
}
