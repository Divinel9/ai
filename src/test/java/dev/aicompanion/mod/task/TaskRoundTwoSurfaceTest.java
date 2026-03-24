package dev.aicompanion.mod.task;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.ai.CompanionPerceptionSnapshot;
import dev.aicompanion.mod.task.auto.AutoRepairTask;
import dev.aicompanion.mod.task.command.CommandParser;
import dev.aicompanion.mod.task.command.CommandValidator;
import dev.aicompanion.mod.task.history.TaskHistory;
import dev.aicompanion.mod.task.skill.SkillEfficiencyBonus;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

final class TaskRoundTwoSurfaceTest {
    @Test
    void roundTwoTaskWrappersProduceStableCodes() {
        CompanionTask repair = new AutoRepairTask().create(200L, "pickaxe");
        TaskTemplateLibrary library = new TaskTemplateLibrary();
        TaskStatisticsCollector collector = new TaskStatisticsCollector();
        TaskPerformanceGrader grader = new TaskPerformanceGrader();
        TaskHistory history = new TaskHistory();
        history.record(new TaskHistory.TaskRecord("auto_repair", "completed", 120L, 200L, ""));
        history.record(new TaskHistory.TaskRecord("auto_repair", "failed", 180L, 400L, "missing_item"));

        assertEquals("AUTO_REPAIR", repair.actionId());
        assertTrue(library.create("repair", Map.of("target", "helmet")).isPresent());
        assertEquals("task:statistics:avg=120:success=0.50:samples=2", collector.collect("auto_repair", history.getHistory()).statusCode());
        assertEquals("task:performance:grade=c:score=50", grader.grade(collector.collect("auto_repair", history.getHistory())).statusCode());
        assertEquals("task:skill:efficiency_bonus:level=3:multiplier=1.15", new SkillEfficiencyBonus().statusCode(3));
    }

    @Test
    void commandAndQueueHelpersStayStructured() {
        CommandParser.ParsedCommand parsed = new CommandParser().parse("repair pickaxe");
        CommandValidator.ValidationResult validation = new CommandValidator().validate(parsed, Set.of("repair", "cleanup"));
        CompanionTask gather = new CompanionTask("AUTO_GATHER", "collect_logs", "test", new JsonObject(), 100L, "request");
        CompanionTask combat = new CompanionTask("AUTO_COMBAT", "fight_zombie", "test", new JsonObject(), 80L, "request");
        List<CompanionTask> ranked = new TaskQueueOptimizer().optimize(List.of(gather, combat), CompanionPerceptionSnapshot.empty());

        assertEquals("task:command:parsed:verb=repair:args=1:valid=true", parsed.statusCode());
        assertEquals("task:command:validation:valid=true:verb=repair:reason=ok", validation.statusCode());
        assertEquals("AUTO_COMBAT", ranked.get(0).actionId());
        assertEquals("task:queue_optimizer:size=2:head=auto_combat:combat", new TaskQueueOptimizer().statusCode(List.of(gather, combat), CompanionPerceptionSnapshot.empty()));
    }
}
