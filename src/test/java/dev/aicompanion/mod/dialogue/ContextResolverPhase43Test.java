package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.task.goal.GoalTracker;
import dev.aicompanion.mod.task.learning.EnvironmentRiskTracker;
import dev.aicompanion.mod.task.learning.TaskSuccessTracker;
import java.util.List;
import org.junit.jupiter.api.Test;

final class ContextResolverPhase43Test {
    @Test
    void parsesGoalIntentAndCreatesGoals() {
        GoalTracker tracker = new GoalTracker();
        ContextResolver resolver = new ContextResolver();

        assertEquals("goal:created:emerald_100", resolver.resolveGoalIntent("에메랄드 100개 모으는 목표", tracker, 10L));
        assertEquals("goal:created:house_1", resolver.resolveGoalIntent("집 짓기 목표", tracker, 20L));
        assertNull(ContextResolver.parseGoalIntent("그냥 가자"));
    }

    @Test
    void buildsLearningContextWithRiskSignals() {
        TaskSuccessTracker tracker = new TaskSuccessTracker();
        tracker.recordResult("build_house", true);
        tracker.recordResult("build_house", true);
        tracker.recordResult("mine_iron", false);
        EnvironmentRiskTracker riskTracker = new EnvironmentRiskTracker();
        riskTracker.recordDanger("cave", "lava");

        List<String> context = new ContextResolver().buildLearningContext(tracker, riskTracker);
        assertTrue(context.stream().anyMatch(entry -> entry.startsWith("learned:build_house=")));
        assertTrue(context.contains("risk:cave=LOW"));
    }
}
