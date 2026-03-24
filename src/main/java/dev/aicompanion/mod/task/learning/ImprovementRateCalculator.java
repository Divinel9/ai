package dev.aicompanion.mod.task.learning;

import java.util.List;
import java.util.Locale;

public final class ImprovementRateCalculator {
    public static final int RATE_WINDOW_SIZE = 10;
    private static final float MINIMUM_HISTORY_SIZE = 2.0f;

    public float calculateRate(String skillName, List<Integer> levelHistory) {
        if (levelHistory == null || levelHistory.size() < MINIMUM_HISTORY_SIZE) {
            return 0.0f;
        }
        int startIndex = Math.max(0, levelHistory.size() - RATE_WINDOW_SIZE);
        List<Integer> window = levelHistory.subList(startIndex, levelHistory.size());
        int first = sanitize(window.get(0));
        int last = sanitize(window.get(window.size() - 1));
        float rate = (last - first) / (float) Math.max(1, window.size() - 1);
        if (normalize(skillName).contains("combat")) {
            rate *= 0.95f;
        }
        return Math.max(-100.0f, Math.min(100.0f, rate));
    }

    private static int sanitize(Integer value) {
        return value == null ? 0 : Math.max(0, value);
    }

    private static String normalize(String skillName) {
        return skillName == null ? "" : skillName.trim().toLowerCase(Locale.ROOT);
    }
}
