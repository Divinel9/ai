package dev.aicompanion.mod.gather.curriculum;

import java.util.LinkedHashMap;
import java.util.Map;

public final class CurriculumProgressDisplay {
    public record ProgressData(
        Map<String, Integer> completionByCurriculum,
        Map<String, Integer> totalByCurriculum,
        Map<String, Integer> percentageByCurriculum,
        String nextMilestone
    ) {
    }

    private ProgressData latest = new ProgressData(Map.of(), Map.of(), Map.of(), "curriculum:milestone:none");

    public ProgressData collectAllProgress(SurvivalCurriculum survival, EconomyCurriculum economy, FarmingCurriculum farming) {
        Map<String, Integer> completion = new LinkedHashMap<>();
        Map<String, Integer> total = new LinkedHashMap<>();
        completion.put("survival", survival == null ? 0 : survival.currentStage().ordinal() + 1);
        total.put("survival", SurvivalCurriculum.Stage.values().length);
        completion.put("economy", economy == null ? 0 : economy.currentStage().ordinal() + 1);
        total.put("economy", EconomyCurriculum.EconStage.values().length);
        completion.put("farming", farming == null ? 0 : farming.currentStage().ordinal() + 1);
        total.put("farming", FarmingCurriculum.FarmStage.values().length);
        Map<String, Integer> percentage = new LinkedHashMap<>();
        completion.forEach((key, value) -> percentage.put(key, calculatePercentage(value, total.getOrDefault(key, 1))));
        this.latest = new ProgressData(Map.copyOf(completion), Map.copyOf(total), Map.copyOf(percentage), getNextMilestone(survival, economy, farming));
        return this.latest;
    }

    public int calculatePercentage(String type) {
        return this.latest.percentageByCurriculum().getOrDefault(type == null ? "" : type, 0);
    }

    public int calculatePercentage(int completed, int total) {
        if (total <= 0) {
            return 0;
        }
        return Math.max(0, Math.min(100, (int) Math.round((completed * 100.0D) / total)));
    }

    public String getNextMilestone() {
        return this.latest.nextMilestone();
    }

    public String getNextMilestone(SurvivalCurriculum survival, EconomyCurriculum economy, FarmingCurriculum farming) {
        int survivalPct = calculatePercentage(survival == null ? 0 : survival.currentStage().ordinal() + 1, SurvivalCurriculum.Stage.values().length);
        int economyPct = calculatePercentage(economy == null ? 0 : economy.currentStage().ordinal() + 1, EconomyCurriculum.EconStage.values().length);
        int farmingPct = calculatePercentage(farming == null ? 0 : farming.currentStage().ordinal() + 1, FarmingCurriculum.FarmStage.values().length);
        if (survivalPct <= economyPct && survivalPct <= farmingPct) {
            return "curriculum:milestone:survival:" + survivalPct;
        }
        if (economyPct <= farmingPct) {
            return "curriculum:milestone:economy:" + economyPct;
        }
        return "curriculum:milestone:farming:" + farmingPct;
    }
}
