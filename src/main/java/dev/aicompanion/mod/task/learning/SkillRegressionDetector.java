package dev.aicompanion.mod.task.learning;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

public final class SkillRegressionDetector {
    public static final int REGRESSION_WINDOW = 20;
    public static final double REGRESSION_DROP_THRESHOLD = 0.15D;
    public static final boolean ALERT_ON_REGRESSION = true;

    public Optional<String> detectRegression(String skillName, List<Integer> levelHistory) {
        if (levelHistory == null || levelHistory.size() < 2) {
            return Optional.empty();
        }
        List<Integer> window = levelHistory.subList(Math.max(0, levelHistory.size() - REGRESSION_WINDOW), levelHistory.size());
        if (window.size() < 4) {
            int previous = Math.max(0, window.get(window.size() - 2));
            int current = Math.max(0, window.get(window.size() - 1));
            int drop = previous - current;
            return drop >= 5 && ALERT_ON_REGRESSION
                ? Optional.of("learning:regression:skill=" + normalize(skillName) + ":drop=" + drop)
                : Optional.empty();
        }
        int midpoint = window.size() / 2;
        double previousAverage = average(window.subList(0, midpoint));
        double currentAverage = average(window.subList(midpoint, window.size()));
        if (previousAverage <= 0.0D) {
            return Optional.empty();
        }
        double dropRatio = (previousAverage - currentAverage) / previousAverage;
        if (!ALERT_ON_REGRESSION || dropRatio < REGRESSION_DROP_THRESHOLD) {
            return Optional.empty();
        }
        int drop = (int) Math.round(previousAverage - currentAverage);
        return Optional.of("learning:regression:skill=" + normalize(skillName) + ":drop=" + Math.max(1, drop));
    }

    private static double average(List<Integer> values) {
        return values.stream().mapToInt(value -> Math.max(0, value)).average().orElse(0.0D);
    }

    private static String normalize(String skillName) {
        return skillName == null ? "unknown" : skillName.trim().toLowerCase(Locale.ROOT);
    }
}
