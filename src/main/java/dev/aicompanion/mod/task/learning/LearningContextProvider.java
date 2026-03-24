package dev.aicompanion.mod.task.learning;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class LearningContextProvider {
    public static final int CONTEXT_UPDATE_INTERVAL = 20;
    public static final int CONTEXT_FIELDS = 20;
    public static final int CONTEXT_CACHE_TTL = 50;
    private long cachedAtTick = Long.MIN_VALUE;
    private Map<String, String> cachedContext = Map.of();

    public List<String> recentLearningSummary(TaskSuccessTracker tracker, LearningReporter reporter) {
        if (tracker == null || reporter == null) {
            return List.of();
        }
        return reporter.generateReport(tracker).stream().limit(3).toList();
    }

    public Map<String, String> buildContext(TaskSuccessTracker tracker, LearningReporter reporter, LearningHealthChecker healthChecker) {
        if (tracker == null || reporter == null || healthChecker == null) {
            return Map.of();
        }
        Set<String> actionIds = tracker.actionIds();
        String topAction = actionIds.stream()
            .sorted((left, right) -> {
                int rateCompare = Double.compare(tracker.getSuccessRate(right), tracker.getSuccessRate(left));
                if (rateCompare != 0) {
                    return rateCompare;
                }
                int sampleCompare = Integer.compare(tracker.sampleCount(right), tracker.sampleCount(left));
                if (sampleCompare != 0) {
                    return sampleCompare;
                }
                return left.compareTo(right);
            })
            .findFirst()
            .orElse("none");
        int totalSamples = actionIds.stream().mapToInt(tracker::sampleCount).sum();
        Map<String, String> context = new LinkedHashMap<>();
        context.put("learning_report", reporter.generateStatus(tracker));
        context.put("learning_health", healthChecker.check(tracker));
        context.put("learning_recent", String.join("|", recentLearningSummary(tracker, reporter)));
        context.put("learning_top_skill", topAction);
        context.put("learning_total_samples", String.valueOf(totalSamples));
        return Map.copyOf(context);
    }

    public Map<String, String> buildContext(
        LearningEngine engine,
        LearningReporter reporter,
        LearningHealthChecker healthChecker,
        Map<String, String> environment,
        long gameTick
    ) {
        long safeTick = Math.max(0L, gameTick);
        if (safeTick - this.cachedAtTick <= CONTEXT_CACHE_TTL && !this.cachedContext.isEmpty()) {
            return this.cachedContext;
        }
        Map<String, String> context = new LinkedHashMap<>();
        if (engine != null) {
            String topSkill = topSkill(engine);
            context.put("learning_report", reporter == null ? "" : reporter.generateStatus(engine.successTracker()));
            context.put("learning_health", healthChecker == null ? "" : healthChecker.check(engine));
            context.put("learning_recent", reporter == null ? "" : String.join("|", recentLearningSummary(engine.successTracker(), reporter)));
            context.put("learning_competency", String.valueOf(engine.competencyReport().averageLevel()));
            context.put("learning_competency_status", engine.competencyReport().statusCode());
            context.put("learning_mastered", String.valueOf(engine.competencyReport().masteredSkills()));
            context.put("learning_tracked_skills", String.valueOf(engine.competencyReport().trackedSkills()));
            context.put("learning_patterns", String.valueOf(engine.learnedSuccessPatterns().size()));
            context.put("learning_generalized", String.valueOf(engine.generalizedPatterns().size()));
            context.put("learning_top_skill", topSkill);
            context.put("learning_top_confidence", topSkill.equals("none") ? "0" : String.valueOf((int) Math.round(engine.skillConfidence(topSkill) * 100.0D)));
            context.put("learning_combat_distance", String.valueOf((int) Math.round(engine.recommendedCombatDistance("skeleton") * 10.0D)));
            context.put("learning_recovery", engine.preferredRecoveryAction(0.35D, true, true, true));
            context.put("learning_resource_buffer", String.valueOf(engine.resourceBufferTarget("torch")));
            context.put("learning_cooperation", engine.preferredCooperationRole("skeleton", "melee"));
            context.put("learning_inventory", String.valueOf((int) Math.round(engine.inventoryKeepBias("torch") * 100.0D)));
            context.put("learning_nether", String.valueOf((int) Math.round(engine.dimensionReadiness("nether") * 100.0D)));
            context.put("learning_end", String.valueOf((int) Math.round(engine.dimensionReadiness("end") * 100.0D)));
        }
        if (environment != null && !environment.isEmpty()) {
            environment.entrySet().stream()
                .limit(CONTEXT_FIELDS - context.size())
                .forEach(entry -> {
                    String key = entry.getKey() == null ? "" : entry.getKey().trim();
                    String value = entry.getValue();
                    if (key.isBlank()) {
                        return;
                    }
                    if (value == null) {
                        return;
                    }
                    context.put(key.startsWith("learning_") ? key : "env_" + key, value);
                });
        }
        this.cachedContext = Map.copyOf(context);
        this.cachedAtTick = safeTick;
        return this.cachedContext;
    }

    private static String topSkill(LearningEngine engine) {
        String bestSkill = "none";
        double bestScore = Double.NEGATIVE_INFINITY;
        for (String skillName : engine.skillLevelTracker().skillNames()) {
            double score = engine.skillConfidence(skillName) * 0.7D
                + (engine.skillLevelTracker().getSkillLevel(skillName) / 100.0D) * 0.3D;
            if (score > bestScore || (score == bestScore && skillName.compareTo(bestSkill) < 0)) {
                bestScore = score;
                bestSkill = skillName;
            }
        }
        return bestSkill;
    }
}
