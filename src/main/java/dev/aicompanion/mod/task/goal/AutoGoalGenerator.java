package dev.aicompanion.mod.task.goal;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.observation.ObservationManager;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

public final class AutoGoalGenerator {
    static final int AUTO_GOAL_CHECK_INTERVAL = 6000;
    private long lastCheckTick = Long.MIN_VALUE;

    public Optional<LongTermGoal> evaluateAndGenerate(CompanionEntity companion, GoalTracker tracker) {
        if (companion == null || tracker == null) {
            return Optional.empty();
        }
        long currentTick = companion.getWorld().getTime();
        if (currentTick - this.lastCheckTick < AUTO_GOAL_CHECK_INTERVAL) {
            return Optional.empty();
        }
        this.lastCheckTick = currentTick;
        if (!hasShelter(companion) && tracker.getGoal("shelter_1").isEmpty()) {
            return Optional.of(new LongTermGoal("shelter_1", "goal:shelter", "shelter", 1, 0, currentTick, GoalPriority.SURVIVAL));
        }
        if (!hasBasicTools(companion) && tracker.getGoal("basic_tools_1").isEmpty()) {
            return Optional.of(new LongTermGoal("basic_tools_1", "goal:basic_tools", "basic_tools", 1, 0, currentTick, GoalPriority.RESOURCE));
        }
        return Optional.empty();
    }

    boolean hasShelter(CompanionEntity companion) {
        return companion != null && companion.getMemorySystem().findNearestPointOfInterest("shelter", companion.getBlockPos(), 128.0D).isPresent();
    }

    boolean hasBasicTools(CompanionEntity companion) {
        if (companion == null || companion.getInventoryController() == null) {
            return false;
        }
        return companion.getInventoryController().countMatchingTarget("pickaxe") > 0
            && companion.getInventoryController().countMatchingTarget("axe") > 0;
    }

    public List<LongTermGoal> generateGoals(ObservationManager observations) {
        if (observations == null) {
            return List.of();
        }
        List<LongTermGoal> generated = new ArrayList<>();
        int surveySignals = observations.stats().getStats().getOrDefault("scan_area", 0)
            + observations.stats().getStats().getOrDefault("inspect_target", 0);
        if (surveySignals == 0) {
            generated.add(new LongTermGoal("survey_1", "goal:survey", "survey", 1, 0, 0L, GoalPriority.EXPLORATION));
        }
        int hazardCount = observations.stats().getStats().getOrDefault("danger_surface", 0)
            + observations.stats().getStats().getOrDefault("movement_hazard", 0)
            + observations.stats().getStats().getOrDefault("forecast", 0);
        boolean recentDanger = observations.dangerPressure() >= 0.65D
            || observations.recentSignals(3).stream().map(signal -> signal.toLowerCase(Locale.ROOT)).anyMatch(signal ->
                signal.startsWith("observation:danger_surface:")
                    || signal.startsWith("observation:movement_hazard:")
                    || signal.startsWith("observation:forecast:")
            );
        if (hazardCount > 0 || recentDanger) {
            generated.add(new LongTermGoal("safety_1", "goal:safety", "safety", 1, 0, 0L, GoalPriority.SURVIVAL));
        }
        return List.copyOf(generated);
    }
}
