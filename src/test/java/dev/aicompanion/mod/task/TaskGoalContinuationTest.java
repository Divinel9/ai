package dev.aicompanion.mod.task;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.task.goal.GoalCelebration;
import dev.aicompanion.mod.task.goal.GoalFallbackStrategy;
import dev.aicompanion.mod.task.goal.GoalPriority;
import dev.aicompanion.mod.task.goal.GoalReporter;
import dev.aicompanion.mod.task.goal.GoalTracker;
import dev.aicompanion.mod.task.goal.LongTermGoal;
import dev.aicompanion.mod.task.goal.PlayerGoalCommand;
import dev.aicompanion.mod.task.report.TaskReportGenerator;
import dev.aicompanion.mod.task.rollback.TaskRollbackManager;
import dev.aicompanion.mod.task.simulation.TaskSimulator;
import dev.aicompanion.mod.task.template.TaskTemplateRegistry;
import java.util.Map;
import org.junit.jupiter.api.Test;

final class TaskGoalContinuationTest {
    @Test
    void rollbackSimulationReportAndTemplateStayStructured() {
        TaskRollbackManager rollback = new TaskRollbackManager();
        rollback.saveCheckpoint("build", Map.of("blocks", 4));
        assertTrue(rollback.rollback("build").isPresent());
        assertEquals("task:rollback:name=build:blocks_removed=4", rollback.emitCode("build", 4));

        TaskSimulator simulator = new TaskSimulator();
        assertTrue(simulator.toStatusCode("build", simulator.simulate("build", Map.of("blocks", 10))).contains("task:simulate:name=build"));

        TaskReportGenerator reportGenerator = new TaskReportGenerator();
        TaskReportGenerator.Phase51TaskReport report = new TaskReportGenerator.Phase51TaskReport(4, 3, 1, 100.0D, "build");
        assertEquals("task:daily_report:completed=3:failed=1:efficiency=75", reportGenerator.toDailyStatusCode(report));

        TaskTemplateRegistry registry = new TaskTemplateRegistry();
        registry.register("build_house", new TaskTemplateRegistry.TaskTemplate("BUILD_STRUCTURE", Map.of("priority_name", "HIGH")));
        assertEquals("BUILD_STRUCTURE", registry.createFromTemplate("build_house", Map.of("shape", "house")).orElseThrow().actionId());
    }

    @Test
    void goalProgressCelebrationFallbackAndPlayerGoalAreStructured() {
        GoalTracker tracker = new GoalTracker();
        tracker.addGoal(new LongTermGoal("emerald_100", "goal:emerald", "emerald", 100, 40, 10L, GoalPriority.RESOURCE));
        assertEquals("task:goal_progress:name=emerald_100:progress=40", tracker.emitProgressStatus("emerald_100"));

        GoalReporter reporter = new GoalReporter();
        assertEquals("task:goal_progress:name=emerald_100:progress=40", reporter.generateProgressCodes(tracker, 1200L).get(0));

        GoalCelebration celebration = new GoalCelebration();
        assertEquals("task:goal_complete:name=emerald_100:celebration=true", celebration.emitGoalComplete("emerald_100", 1000L));

        LongTermGoal failed = new LongTermGoal("wood_100", "goal:wood", "wood", 100, 20, 10L, GoalPriority.RESOURCE);
        assertEquals("wood_100_alt", new GoalFallbackStrategy().suggestAlternative(failed).orElseThrow().goalId());

        PlayerGoalCommand command = new PlayerGoalCommand();
        assertEquals("task:goal_set:name=diamond_10:target=10", command.emitCode(command.parse("diamond", 10, 20L).orElseThrow()));
    }
}
