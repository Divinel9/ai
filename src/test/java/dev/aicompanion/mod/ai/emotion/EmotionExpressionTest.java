package dev.aicompanion.mod.ai.emotion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class EmotionExpressionTest {
    @Test
    void plansGestureAndParticlesForExcitedEmotion() {
        EmotionExpression expression = new EmotionExpression();
        EmotionExpression.ExpressionPlan plan = expression.plan(EmotionState.EXCITED, true, true);
        assertEquals("jump", plan.gesture());
        assertTrue(plan.spawnParticles());
    }
}
