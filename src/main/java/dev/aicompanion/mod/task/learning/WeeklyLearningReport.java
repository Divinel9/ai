package dev.aicompanion.mod.task.learning;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public final class WeeklyLearningReport {
    public static final long WEEKLY_TICKS = 168000L;
    public static final int TREND_ANALYSIS_POINTS = 7;
    public static final double WEAKNESS_THRESHOLD = 0.4D;
    private static final int WEEKLY_TOP_SKILL_LIMIT = 5;

    public String generateWeeklyReport(List<String> dailySummaries, Map<String, Integer> weeklyLevelChanges) {
        int summaryCount = dailySummaries == null ? 0 : dailySummaries.size();
        Map<String, Integer> safeChanges = weeklyLevelChanges == null ? Map.of() : weeklyLevelChanges;
        String topSkills = safeChanges.entrySet().stream()
            .sorted(Map.Entry.<String, Integer>comparingByValue(Comparator.reverseOrder()).thenComparing(Map.Entry.comparingByKey()))
            .limit(WEEKLY_TOP_SKILL_LIMIT)
            .map(entry -> entry.getKey() + "=" + entry.getValue())
            .collect(Collectors.joining(","));
        String weakSkills = safeChanges.entrySet().stream()
            .filter(entry -> entry.getValue() <= 0 || Math.abs(entry.getValue()) <= Math.ceil(WEAKNESS_THRESHOLD * 10.0D))
            .sorted(Map.Entry.comparingByKey())
            .limit(WEEKLY_TOP_SKILL_LIMIT)
            .map(Map.Entry::getKey)
            .collect(Collectors.joining(","));
        return "learning:weekly:days="
            + Math.min(TREND_ANALYSIS_POINTS, summaryCount)
            + ":tracked="
            + safeChanges.size()
            + ":top="
            + topSkills
            + ":weak="
            + weakSkills;
    }

    public String generateForEngine(LearningEngine engine, List<String> dailySummaries, long currentTick) {
        if (engine == null) {
            return generateWeeklyReport(dailySummaries, Map.of());
        }
        Map<String, Integer> changes = new java.util.LinkedHashMap<>();
        for (String skillName : engine.skillLevelTracker().skillNames()) {
            List<Integer> history = engine.skillLevelTracker().levelHistory(skillName);
            int change = history.size() >= 2 ? history.get(history.size() - 1) - history.get(0) : engine.skillLevelTracker().getSkillLevel(skillName);
            changes.put(skillName, change);
        }
        String base = generateWeeklyReport(dailySummaries, changes);
        return base
            + ":patterns="
            + engine.learnedSuccessPatterns().size()
            + ":competency="
            + engine.competencyReport().averageLevel()
            + ":week="
            + Math.max(0L, currentTick / WEEKLY_TICKS);
    }
}
