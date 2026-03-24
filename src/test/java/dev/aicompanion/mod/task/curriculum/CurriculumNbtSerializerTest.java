package dev.aicompanion.mod.task.curriculum;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import dev.aicompanion.mod.task.skill.SkillRegistry;
import java.util.List;
import org.junit.jupiter.api.Test;

final class CurriculumNbtSerializerTest {
    @Test
    void serializerRoundTripsCurrentGoalAndHistory() {
        AutoCurriculumEngine engine = new AutoCurriculumEngine();
        engine.restoreState(
            new CurriculumGoal("goal_current", SkillRegistry.SkillCategory.MINING, 4, List.of("mine_iron"), List.of("mine_diamond"), CurriculumGoal.GoalStatus.IN_PROGRESS),
            120L,
            List.of(new CurriculumGoal("goal_plan", SkillRegistry.SkillCategory.BUILDING, 3, List.of(), List.of(), CurriculumGoal.GoalStatus.PENDING)),
            List.of(new CurriculumHistoryEntry(new CurriculumGoal("goal_done", SkillRegistry.SkillCategory.COMBAT, 5, List.of(), List.of(), CurriculumGoal.GoalStatus.COMPLETED), true, 40L, 200L, "")),
            java.util.Map.of(SkillRegistry.SkillCategory.MINING, 1.5D),
            List.of(new AutoCurriculumEngine.CurriculumEventRecord(AutoCurriculumEngine.CurriculumEvent.GOAL_COMPLETED, "curriculum:event", 200L)),
            240L,
            "overworld:plains",
            1,
            "curriculum:progress:active",
            "curriculum:milestone:test",
            "curriculum:difficulty:6"
        );

        CurriculumNbtSerializer serializer = new CurriculumNbtSerializer();
        AutoCurriculumEngine restored = new AutoCurriculumEngine();
        serializer.deserialize(serializer.serialize(engine), restored);

        assertEquals("goal_current", restored.currentGoal().description());
        assertFalse(restored.plannedGoals().isEmpty());
        assertFalse(restored.history().isEmpty());
        assertEquals("curriculum:milestone:test", restored.milestoneCode());
    }
}
