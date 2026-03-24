package dev.aicompanion.mod.task.longterm;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class LongTermGoalDecomposerTest {
    @Test
    void testDiamondGearGoal() {
        LongTermGoalManager.LongTermGoal goal = new LongTermGoalManager.LongTermGoal("diamond_gear", "diamond_chestplate", 1, 0, 0L);
        var tasks = new LongTermGoalDecomposer().decompose(goal, LongTermGoalDecomposer.DECOMPOSE_MAX_STEPS);
        assertEquals("GATHER_RESOURCE", tasks.getFirst().actionId());
    }

    @Test
    void testHouseGoalCreatesBuildPhases() {
        LongTermGoalManager.LongTermGoal goal = new LongTermGoalManager.LongTermGoal("house_upgrade", "house", 1, 0, 0L);
        var tasks = new LongTermGoalDecomposer().decompose(goal, LongTermGoalDecomposer.DECOMPOSE_MAX_STEPS);
        assertEquals("EXPLORE_AREA", tasks.getFirst().actionId());
        assertTrue(tasks.stream().anyMatch(task -> task.actionId().equals("BUILD_STRUCTURE")));
    }
}
