package dev.aicompanion.mod.task.curriculum;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.task.skill.SkillRecord;
import dev.aicompanion.mod.task.skill.SkillRegistry;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

final class AutoCurriculumEngineTest {
    @Test
    void analyzesSkillInventoryByCategory() {
        AutoCurriculumEngine engine = new AutoCurriculumEngine();
        SkillRegistry registry = new SkillRegistry();
        registry.register(new SkillRecord("mine_iron", "mine iron", "status:ok", Map.of(), 0.8D, 1, 1L, 5L, SkillRegistry.SkillCategory.MINING, Set.of(), List.of()));
        registry.register(new SkillRecord("fight_zombie", "fight zombie", "status:ok", Map.of(), 0.4D, 1, 1L, 10L, SkillRegistry.SkillCategory.COMBAT, Set.of(), List.of()));

        AutoCurriculumEngine.SkillInventoryReport report = engine.analyzeSkillInventory(registry);
        assertEquals(2, report.totalSkills());
        assertEquals(1, report.categoryCounts().get(SkillRegistry.SkillCategory.MINING));
        assertTrue(report.categorySuccessRates().get(SkillRegistry.SkillCategory.MINING) > report.categorySuccessRates().get(SkillRegistry.SkillCategory.COMBAT));
    }

    @Test
    void longTermGoalDecompositionBuildsPrerequisiteGoals() {
        AutoCurriculumEngine engine = new AutoCurriculumEngine();
        SkillRegistry registry = new SkillRegistry();
        CurriculumGoal diamondGoal = engine.decomposeLongTermGoal("diamond_gear").get(0);
        List<CurriculumGoal> chain = engine.buildPrerequisiteChain(diamondGoal, registry);
        assertFalse(chain.isEmpty());
        assertTrue(chain.stream().allMatch(goal -> goal.status() == CurriculumGoal.GoalStatus.PENDING));
    }

    @Test
    void diversityPreventsLongSingleCategoryRuns() {
        AutoCurriculumEngine engine = new AutoCurriculumEngine();
        List<CurriculumGoal> diversified = engine.ensureDiversity(List.of(
            new CurriculumGoal("a", SkillRegistry.SkillCategory.COMBAT, 4, List.of(), List.of(), CurriculumGoal.GoalStatus.PENDING),
            new CurriculumGoal("b", SkillRegistry.SkillCategory.COMBAT, 4, List.of(), List.of(), CurriculumGoal.GoalStatus.PENDING),
            new CurriculumGoal("c", SkillRegistry.SkillCategory.COMBAT, 4, List.of(), List.of(), CurriculumGoal.GoalStatus.PENDING),
            new CurriculumGoal("d", SkillRegistry.SkillCategory.MINING, 4, List.of(), List.of(), CurriculumGoal.GoalStatus.PENDING)
        ));
        assertEquals("d", diversified.get(2).description());
    }

    @Test
    void progressReportSummarizesRecentHistory() {
        AutoCurriculumEngine engine = new AutoCurriculumEngine();
        engine.recordCompletion(new CurriculumGoal("goal_a", SkillRegistry.SkillCategory.MINING, 3, List.of(), List.of(), CurriculumGoal.GoalStatus.IN_PROGRESS), true, 100L);
        engine.recordCompletion(new CurriculumGoal("goal_b", SkillRegistry.SkillCategory.COMBAT, 4, List.of(), List.of(), CurriculumGoal.GoalStatus.IN_PROGRESS), false, 100L);
        AutoCurriculumEngine.CurriculumProgressReport report = engine.getProgressReport();
        assertNotNull(report);
        assertTrue(report.recentSuccessRate() >= 0.0D);
        assertTrue(report.recentSuccessRate() <= 1.0D);
    }
}
