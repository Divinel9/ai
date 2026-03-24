package dev.aicompanion.mod.task;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.task.longterm.EmotionState;
import dev.aicompanion.mod.task.longterm.GoalCompletionReporter;
import dev.aicompanion.mod.task.longterm.LongTermGoalManager;
import dev.aicompanion.mod.task.longterm.ResourcePlanner;
import net.minecraft.nbt.NbtCompound;
import org.junit.jupiter.api.Test;

class LongTermGoalPhase51Test {
    @Test
    void longTermGoalManagerTracksProgressCompletionAndArchive() {
        LongTermGoalManager manager = new LongTermGoalManager();
        manager.setGoal(new LongTermGoalManager.LongTermGoal("collect", "emerald", 100, 0, 0L));

        assertTrue(manager.getActiveGoal().isPresent());
        assertFalse(manager.updateProgress("emerald", 50));
        assertEquals(0.5D, manager.getProgressPercent());
        assertTrue(manager.updateProgress("emerald", 50));
        assertTrue(manager.getCompletedGoals().size() == 1);

        manager.setGoal(new LongTermGoalManager.LongTermGoal("collect", "diamond", 10, 0, 0L));
        assertTrue(manager.abandonGoal("manual").startsWith("goal:abandoned:collect"));
        assertEquals(1, manager.getArchivedGoals().size());
    }

    @Test
    void longTermGoalManagerSupportsNbtRoundTrip() {
        LongTermGoalManager manager = new LongTermGoalManager();
        manager.setGoal(new LongTermGoalManager.LongTermGoal("collect", "emerald", 100, 20, 5L));
        NbtCompound nbt = new NbtCompound();
        manager.writeNbt(nbt);

        LongTermGoalManager restored = new LongTermGoalManager();
        restored.readNbt(nbt);
        assertEquals("emerald", restored.getActiveGoal().orElseThrow().target());
        assertEquals(20, restored.getActiveGoal().orElseThrow().currentCount());
    }

    @Test
    void resourcePlannerAndCompletionReporterMatchGoalType() {
        ResourcePlanner planner = new ResourcePlanner();
        GoalCompletionReporter reporter = new GoalCompletionReporter();

        assertEquals(2, planner.planResources("collect", "emerald", 50).size());
        assertEquals(8, planner.planResources("craft", "diamond_chestplate", 1).getFirst().needed());
        assertTrue(reporter.report("collect", "emerald", 1200L).contains("duration=1200"));
        assertEquals(EmotionState.EXCITED, reporter.getCompletionEmotion());
    }
}
