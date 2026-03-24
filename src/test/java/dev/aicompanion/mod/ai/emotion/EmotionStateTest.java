package dev.aicompanion.mod.ai.emotion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class EmotionStateTest {
    @Test void afraidHasHigherPriorityThanAlert() { assertTrue(EmotionState.AFRAID.getPriority() > EmotionState.ALERT.getPriority()); }
    @Test void testPriorityOrdering() {
        assertTrue(EmotionState.AFRAID.priority() > EmotionState.ALERT.priority());
        assertTrue(EmotionState.ALERT.priority() > EmotionState.EXCITED.priority());
        assertTrue(EmotionState.EXCITED.priority() > EmotionState.SAD.priority());
        assertTrue(EmotionState.SAD.priority() > EmotionState.HAPPY.priority());
        assertTrue(EmotionState.HAPPY.priority() > EmotionState.TIRED.priority());
        assertTrue(EmotionState.TIRED.priority() > EmotionState.BORED.priority());
        assertTrue(EmotionState.BORED.priority() > EmotionState.CALM.priority());
    }
    @Test void excitedDurationMatchesSpec() { assertEquals(1200, EmotionState.EXCITED.getDurationTicks()); }
    @Test void calmHasNoDuration() { assertEquals(0, EmotionState.CALM.getDurationTicks()); }
}
