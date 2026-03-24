package dev.aicompanion.mod.ai.emotion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class EmotionTransitionRuleTest {
    @Test
    void escalatesToAfraidOnLowHealth() {
        EmotionTransitionRule rule = new EmotionTransitionRule();
        EmotionTransitionRule.TransitionDecision decision = rule.evaluate(EmotionState.CALM, false, true, false, false);
        assertEquals(EmotionState.AFRAID, decision.target());
        assertTrue(decision.urgent());
    }
}
