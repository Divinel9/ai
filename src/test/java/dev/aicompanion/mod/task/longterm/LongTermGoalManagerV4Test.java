package dev.aicompanion.mod.task.longterm;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class LongTermGoalManagerV4Test {
    @Test
    void routineBonusTracksActiveGoalSurface() {
        LongTermGoalManager manager = new LongTermGoalManager();
        manager.setGoal(new LongTermGoalManager.LongTermGoal("equipment_upgrade", "diamond_set", 6, 0, 0L));

        assertTrue(manager.routineBonus("mine_resource") > 0.0D);
        assertTrue(manager.routineBonus("trade_route") == 0.0D);
        assertTrue(manager.activeGoalContextCode().contains("type=equipment_upgrade"));
        assertTrue(manager.activeGoalContextCode().contains("next=gather_iron_for_pickaxe"));
    }

    @Test
    void deathResetKeepsCompletionHistoryButClearsActiveGoals() {
        LongTermGoalManager manager = new LongTermGoalManager();
        manager.setGoal(new LongTermGoalManager.LongTermGoal("collect", "emerald", 4, 0, 0L));

        assertTrue(manager.updateProgress("emerald", 4));
        assertEquals(1, manager.getCompletedGoals().size());

        manager.resetGoals(true);

        assertTrue(manager.getActiveGoal().isEmpty());
        assertEquals(1, manager.getCompletedGoals().size());
        assertTrue(manager.statisticsSummary().contains("completed=1"));
    }

    @Test
    void majorDiscoveriesCanSeedRelatedGoals() {
        LongTermGoalManager manager = new LongTermGoalManager();

        assertTrue(manager.registerDiscoveryGoal("stronghold", 200L));
        assertEquals("ender_portal", manager.getActiveGoal().orElseThrow().target());

        LongTermGoalManager debrisManager = new LongTermGoalManager();
        assertTrue(debrisManager.registerDiscoveryGoal("ancient_debris", 400L));
        assertEquals("ancient_debris", debrisManager.getActiveGoal().orElseThrow().target());
    }

    @Test
    void learningConfidenceAdjustsGoalDifficultySurface() {
        LongTermGoalManager manager = new LongTermGoalManager();
        LongTermGoalManager.LongTermGoal goal = new LongTermGoalManager.LongTermGoal("equipment_upgrade", "diamond_set", 6, 0, 0L);

        assertEquals("fight", manager.learningDomainFor(goal));
        assertEquals(LongTermGoalManager.GoalDifficulty.MEDIUM, manager.applyLearningConfidence(LongTermGoalManager.GoalDifficulty.HARD, 0.85D));
        assertEquals(LongTermGoalManager.GoalDifficulty.EPIC, manager.applyLearningConfidence(LongTermGoalManager.GoalDifficulty.HARD, 0.2D));
    }
}
