package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class GatherGoalManagerTest {

    @Test
    void testGoalManagement() {
        GatherGoalManager manager = new GatherGoalManager();

        assertTrue(manager.setGatherGoal("coal", 12));
        assertEquals("gather:goal_progress:item=coal:current=4:target=12:done=false", manager.checkGoalProgress("coal", 4));
    }

    @Test
    void testGoalCompletion() {
        GatherGoalManager manager = new GatherGoalManager();
        manager.setGatherGoal("coal", 12);

        assertEquals("gather.goal_complete:item=coal:count=12", manager.onGoalComplete("coal", 12));
    }
}
