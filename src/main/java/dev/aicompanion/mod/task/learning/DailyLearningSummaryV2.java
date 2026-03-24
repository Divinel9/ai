package dev.aicompanion.mod.task.learning;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public final class DailyLearningSummaryV2 {
    public static final long SUMMARY_INTERVAL_TICKS = 24000L;
    public static final int TOP_IMPROVEMENTS = 5;
    public static final int REPORT_MAX_ITEMS = 10;

    public String generateDailySummary(Map<String, Integer> levelChanges, int tasksCompleted, long dayTick) {
        Map<String, Integer> safeLevelChanges = levelChanges == null ? Map.of() : levelChanges;
        String topSkills = safeLevelChanges.entrySet().stream()
            .sorted(Map.Entry.<String, Integer>comparingByValue(Comparator.reverseOrder()).thenComparing(Map.Entry.comparingByKey()))
            .limit(TOP_IMPROVEMENTS)
            .map(entry -> entry.getKey() + "=" + entry.getValue())
            .collect(Collectors.joining(","));
        return "learning:daily_v2:day="
            + Math.max(0L, dayTick / SUMMARY_INTERVAL_TICKS)
            + ":tasks="
            + Math.max(0, tasksCompleted)
            + ":skill_changes="
            + safeLevelChanges.size()
            + ":top="
            + topSkills;
    }

    public String generateForEngine(LearningEngine engine, int tasksCompleted, long gameTick) {
        if (engine == null) {
            return generateDailySummary(Map.of(), tasksCompleted, gameTick);
        }
        Map<String, Integer> levelChanges = new java.util.LinkedHashMap<>();
        for (String skillName : engine.skillLevelTracker().skillNames()) {
            List<Integer> history = engine.skillLevelTracker().levelHistory(skillName);
            if (history.size() >= 2) {
                levelChanges.put(skillName, history.get(history.size() - 1) - history.get(0));
            } else {
                levelChanges.put(skillName, engine.skillLevelTracker().getSkillLevel(skillName));
            }
        }
        String base = generateDailySummary(levelChanges, tasksCompleted, gameTick);
        return base
            + ":patterns="
            + engine.learnedSuccessPatterns().size()
            + ":generalized="
            + engine.generalizedPatterns().size()
            + ":competency="
            + engine.competencyReport().averageLevel();
    }
}
