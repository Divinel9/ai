package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class GreetingContextClassifierTest {
    @Test
    void morning() {
        assertEquals(GreetingContextClassifier.GreetingContext.MORNING, GreetingContextClassifier.classify(3000L, false, false));
    }

    @Test
    void evening() {
        assertEquals(GreetingContextClassifier.GreetingContext.EVENING, GreetingContextClassifier.classify(15000L, false, false));
    }

    @Test
    void postCombatWinsPriority() {
        assertEquals(GreetingContextClassifier.GreetingContext.POST_COMBAT, GreetingContextClassifier.classify(3000L, true, false));
    }

    @Test
    void testGreetingClassification() {
        assertEquals("greeting.long_absence", GreetingContextClassifier.classifyGreeting(3000L, 10.0D, 24000L));
    }

    @Test
    void testGreetingDedup() {
        assertTrue(GreetingContextClassifier.wasRecentlyGreeted(100L, 200L));
    }
}
