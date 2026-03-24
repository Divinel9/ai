package dev.aicompanion.mod.task.condition;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class ConditionalStepExecutorTest {
    @Test
    void testWeatherCondition() {
        ConditionalStepExecutor executor = new ConditionalStepExecutor();
        assertTrue(executor.shouldExecute(new ConditionalStepExecutor.PlanCondition(ConditionalStepExecutor.ConditionType.ANY), null, null));
        assertFalse(executor.shouldExecute(new ConditionalStepExecutor.PlanCondition(ConditionalStepExecutor.ConditionType.RAINING), null, null));
    }
}
