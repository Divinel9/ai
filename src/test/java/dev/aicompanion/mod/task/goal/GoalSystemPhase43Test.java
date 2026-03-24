package dev.aicompanion.mod.task.goal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.observation.ObservationManager;
import dev.aicompanion.mod.relationship.RelationshipState;
import net.minecraft.nbt.NbtCompound;
import org.junit.jupiter.api.Test;

final class GoalSystemPhase43Test {
    @Test
    void longTermGoalProgressAndImmutabilityHold() {
        LongTermGoal goal = new LongTermGoal("emerald_100", "goal:emerald", "emerald", 100, 45, 10L, GoalPriority.RESOURCE);

        assertEquals(0.45D, goal.progress(), 0.0001D);
        assertFalse(goal.isComplete());
        assertNotEquals(goal, goal.withCurrentValue(50));
        assertEquals(50, goal.withCurrentValue(50).currentValue());
    }

    @Test
    void trackerHandlesPriorityProgressRewardFallbackAndNbt() {
        GoalTracker tracker = new GoalTracker();
        LongTermGoal building = new LongTermGoal("house_1", "goal:house", "house", 1, 0, 30L, GoalPriority.BUILDING);
        LongTermGoal survival = new LongTermGoal("shelter_1", "goal:shelter", "shelter", 1, 0, 20L, GoalPriority.SURVIVAL);

        assertTrue(tracker.addGoal(building));
        assertTrue(tracker.addGoal(survival));
        assertEquals("shelter_1", tracker.getHighestPriorityGoal().orElseThrow().goalId());
        assertEquals("goal:progress:house_1:current=1", tracker.updateProgress("house_1", 1));
        assertEquals("goal:complete:house_1", tracker.updateProgress("house_1", 1));

        RelationshipState relationship = new RelationshipState();
        int before = relationship.cooperation();
        tracker.onGoalComplete("house_1", relationship);
        assertEquals(before + GoalTracker.GOAL_COMPLETE_REWARD, relationship.cooperation());

        LongTermGoal resource = new LongTermGoal("wood_100", "goal:wood", "wood", 100, 0, 10L, GoalPriority.RESOURCE);
        tracker.addGoal(resource);
        assertEquals("goal:failed:wood_100:alternative:wood_100_fallback", tracker.failGoal("wood_100", "slow"));
        assertEquals(50, tracker.getGoal("wood_100_fallback").orElseThrow().targetValue());

        NbtCompound nbt = tracker.saveToNbt();
        GoalTracker restored = new GoalTracker();
        restored.loadFromNbt(nbt);
        assertEquals(tracker.getActiveGoals().size(), restored.getActiveGoals().size());
    }

    @Test
    void dependencyReporterCelebrationAndHistoryWorkTogether() {
        GoalDependency dependency = new GoalDependency();
        dependency.addDependency("house", "wood");
        assertFalse(dependency.canStart("house"));
        dependency.markCompleted("wood");
        assertTrue(dependency.canStart("house"));

        GoalTracker tracker = new GoalTracker();
        tracker.addGoal(new LongTermGoal("emerald_100", "goal:emerald", "emerald", 100, 40, 10L, GoalPriority.RESOURCE));
        GoalReporter reporter = new GoalReporter();
        assertEquals("goal:report:emerald_100:40%", reporter.generateReport(tracker, 12000L).getFirst());

        GoalCelebration celebration = new GoalCelebration();
        assertEquals("goal:celebrate:emerald_100", celebration.triggerCelebration("emerald_100", 1000L));
        assertEquals(null, celebration.triggerCelebration("emerald_100", 1100L));

        GoalHistory history = new GoalHistory();
        history.addToHistory(tracker.getGoal("emerald_100").orElseThrow(), "complete", 1L);
        history.addToHistory(new LongTermGoal("wood_10", "goal:wood", "wood", 10, 5, 2L, GoalPriority.RESOURCE), "failed", 2L);
        history.addToHistory(new LongTermGoal("house_1", "goal:house", "house", 1, 0, 3L, GoalPriority.BUILDING), "complete", 3L);
        assertEquals(2.0D / 3.0D, history.getCompletionRate(), 0.0001D);
    }

    @Test
    void autoGoalGeneratorUsesObservationPressureForSurveyAndSafetyGoals() {
        AutoGoalGenerator generator = new AutoGoalGenerator();
        ObservationManager observations = new ObservationManager();

        assertTrue(generator.generateGoals(observations).stream().anyMatch(goal -> goal.goalId().equals("survey_1")));

        observations.captureSignal("observation:forecast:danger:radius=12:reason=night:severity=72", 100L, "autonomous");
        observations.captureSignal("observation:movement_hazard:level=caution:risk=58:pos=1,64,1", 120L, "autonomous");

        assertTrue(generator.generateGoals(observations).stream().anyMatch(goal -> goal.goalId().equals("safety_1")));
    }
}
