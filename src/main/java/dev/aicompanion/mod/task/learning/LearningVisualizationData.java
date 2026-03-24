package dev.aicompanion.mod.task.learning;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public final class LearningVisualizationData {
    private static final double DEFAULT_BASELINE = 0.5D;
    private static final int SMOOTHING_WINDOW = 3;

    public List<Float> getTrend(String taskType, int dataPoints, TaskSuccessTracker tracker) {
        int safePoints = Math.max(1, dataPoints);
        double rate = tracker == null ? DEFAULT_BASELINE : tracker.getSuccessRate(taskType);
        int samples = tracker == null ? 0 : tracker.sampleCount(taskType);
        double sampleCoverage = Math.min(1.0D, samples / (double) Math.max(1, TaskSuccessTracker.LEARNING_WINDOW_SIZE));
        double baseline = DEFAULT_BASELINE + ((rate - DEFAULT_BASELINE) * sampleCoverage * 0.35D);
        List<Float> trend = new ArrayList<>(safePoints);
        for (int index = 0; index < safePoints; index++) {
            double progress = safePoints == 1 ? 1.0D : index / (double) (safePoints - 1);
            double eased = smoothstep(progress);
            double value = clamp(baseline + ((rate - baseline) * eased));
            trend.add((float) value);
        }
        return List.copyOf(trend);
    }

    public Map<String, Integer> getProgressData(Map<String, Integer> skillLevels) {
        if (skillLevels == null || skillLevels.isEmpty()) {
            return Map.of();
        }
        return skillLevels.entrySet().stream()
            .filter(entry -> entry.getKey() != null && !entry.getKey().isBlank())
            .sorted(Map.Entry.<String, Integer>comparingByValue(Comparator.reverseOrder()).thenComparing(Map.Entry.comparingByKey()))
            .collect(Collectors.toMap(
                Map.Entry::getKey,
                entry -> clampLevel(entry.getValue()),
                (left, right) -> left,
                LinkedHashMap::new
            ));
    }

    public List<Integer> getTrendData(List<Integer> recentScores) {
        if (recentScores == null || recentScores.isEmpty()) {
            return List.of();
        }
        List<Integer> trend = new ArrayList<>(recentScores.size());
        for (int index = 0; index < recentScores.size(); index++) {
            int start = Math.max(0, index - (SMOOTHING_WINDOW - 1));
            double average = 0.0D;
            int count = 0;
            for (int scoreIndex = start; scoreIndex <= index; scoreIndex++) {
                Integer score = recentScores.get(scoreIndex);
                average += score == null ? 0 : Math.max(0, score);
                count++;
            }
            trend.add((int) Math.round(average / Math.max(1, count)));
        }
        return List.copyOf(trend);
    }

    public String emitCode(Map<String, Integer> data) {
        if (data == null || data.isEmpty()) {
            return "learning:visualization:skills=0:top=none:avg=0:spread=0";
        }
        Map<String, Integer> progress = getProgressData(data);
        if (progress.isEmpty()) {
            return "learning:visualization:skills=0:top=none:avg=0:spread=0";
        }
        Map.Entry<String, Integer> top = progress.entrySet().iterator().next();
        double average = progress.values().stream().mapToInt(Integer::intValue).average().orElse(0.0D);
        int min = progress.values().stream().mapToInt(Integer::intValue).min().orElse(0);
        int max = progress.values().stream().mapToInt(Integer::intValue).max().orElse(0);
        return "learning:visualization:skills="
            + progress.size()
            + ":top="
            + top.getKey()
            + ":avg="
            + (int) Math.round(average)
            + ":spread="
            + Math.max(0, max - min);
    }

    public Map<String, Integer> getProgressData(LearningEngine engine) {
        if (engine == null) {
            return Map.of();
        }
        Map<String, Integer> skillLevels = new LinkedHashMap<>();
        for (String skillName : engine.skillLevelTracker().skillNames()) {
            skillLevels.put(skillName, engine.skillLevelTracker().getSkillLevel(skillName));
        }
        return getProgressData(skillLevels);
    }

    public String emitCode(LearningEngine engine) {
        if (engine == null) {
            return emitCode(Map.of());
        }
        Map<String, Integer> progress = getProgressData(engine);
        String base = emitCode(progress);
        if (progress.isEmpty()) {
            return base + ":patterns=0:confidence=0";
        }
        String topSkill = progress.keySet().iterator().next();
        return base
            + ":patterns="
            + engine.learnedSuccessPatterns().size()
            + ":confidence="
            + (int) Math.round(engine.skillConfidence(topSkill) * 100.0D);
    }

    private static double smoothstep(double value) {
        double clamped = Math.max(0.0D, Math.min(1.0D, value));
        return clamped * clamped * (3.0D - (2.0D * clamped));
    }

    private static double clamp(double value) {
        return Math.max(0.0D, Math.min(1.0D, value));
    }

    private static int clampLevel(Integer level) {
        return Math.max(0, Math.min(100, level == null ? 0 : level));
    }
}
