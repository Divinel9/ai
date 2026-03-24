package dev.aicompanion.mod.task.learning;

import java.util.List;

public final class PlateauDetector {
    public static final int PLATEAU_WINDOW_SIZE = 20;
    public static final double PLATEAU_VARIANCE_THRESHOLD = 0.02D;
    public static final boolean STRATEGY_CHANGE_ON_PLATEAU = true;
    private final ImprovementRateCalculator rateCalculator = new ImprovementRateCalculator();

    public boolean isOnPlateau(String skillName, List<Integer> levelHistory, int windowSize) {
        if (levelHistory == null || levelHistory.size() < 2) {
            return false;
        }
        int safeWindowSize = Math.max(2, Math.min(PLATEAU_WINDOW_SIZE, windowSize));
        int startIndex = Math.max(0, levelHistory.size() - safeWindowSize);
        List<Integer> window = levelHistory.subList(startIndex, levelHistory.size());
        int min = Integer.MAX_VALUE;
        int max = Integer.MIN_VALUE;
        for (Integer value : window) {
            int sanitized = value == null ? 0 : Math.max(0, value);
            min = Math.min(min, sanitized);
            max = Math.max(max, sanitized);
        }
        double variance = (max - min) / 100.0D;
        double rate = Math.abs(rateCalculator.calculateRate(skillName, window));
        return variance <= PLATEAU_VARIANCE_THRESHOLD && rate <= 0.5D;
    }

    public String recommendStrategy(String skillName, List<Integer> levelHistory) {
        if (!STRATEGY_CHANGE_ON_PLATEAU || !isOnPlateau(skillName, levelHistory, PLATEAU_WINDOW_SIZE)) {
            return "learning:plateau:skill=" + normalize(skillName) + ":action=continue";
        }
        return "learning:plateau:skill=" + normalize(skillName) + ":action=change_strategy";
    }

    private String normalize(String skillName) {
        return skillName == null ? "unknown" : skillName.trim().toLowerCase(java.util.Locale.ROOT);
    }
}
