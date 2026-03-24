package dev.aicompanion.mod.ai;

import static org.junit.jupiter.api.Assertions.*;

import dev.aicompanion.mod.ai.emotion.EmotionController;
import dev.aicompanion.mod.ai.emotion.EmotionState;
import dev.aicompanion.mod.ai.emotion.HealthEmotionTrigger;
import dev.aicompanion.mod.ai.emotion.HostileDetectionTrigger;
import dev.aicompanion.mod.ai.emotion.IdleBoredTrigger;
import dev.aicompanion.mod.ai.personality.PersonalityType;
import java.util.EnumSet;
import java.util.Optional;
import org.junit.jupiter.api.Test;

final class EmotionControllerTest {

    @Test
    void initialEmotionIsCalm() {
        EmotionController controller = new EmotionController();
        assertEquals(EmotionState.CALM, controller.getCurrent());
    }

    @Test
    void hostileDetectedTransitionsToAlert() {
        EmotionController controller = new EmotionController();
        HostileDetectionTrigger trigger = new HostileDetectionTrigger();
        Optional<EmotionState> result = trigger.evaluate(2);
        assertTrue(result.isPresent());
        assertEquals(EmotionState.ALERT, result.get());
        boolean transitioned = controller.requestTransition(result.get(), "hostile_detected", 100L);
        assertTrue(transitioned);
        assertEquals(EmotionState.ALERT, controller.getCurrent());
        assertTrue(controller.getLastTransitionCode().contains("emotion:changed:calm"));
    }

    @Test
    void lowHealthTransitionsToAfraid() {
        EmotionController controller = new EmotionController();
        HealthEmotionTrigger trigger = new HealthEmotionTrigger();
        double healthPct = 5.0 / 20.0;
        Optional<EmotionState> result = trigger.evaluate(healthPct);
        assertTrue(result.isPresent());
        assertEquals(EmotionState.AFRAID, result.get());
        boolean transitioned = controller.requestTransition(result.get(), "low_health", 100L);
        assertTrue(transitioned);
        assertEquals(EmotionState.AFRAID, controller.getCurrent());
    }

    @Test
    void idleTicksTransitionsToBored() {
        IdleBoredTrigger trigger = new IdleBoredTrigger();
        Optional<EmotionState> tooEarly = trigger.evaluate(5999L);
        assertTrue(tooEarly.isEmpty());
        Optional<EmotionState> enough = trigger.evaluate(6000L);
        assertTrue(enough.isPresent());
        assertEquals(EmotionState.BORED, enough.get());
        EmotionController controller = new EmotionController();
        controller.requestTransition(enough.get(), "idle_bored", 6000L);
        assertEquals(EmotionState.BORED, controller.getCurrent());
    }

    @Test
    void emotionExpiryReturnsToCalm() {
        EmotionController controller = new EmotionController();
        controller.requestTransition(EmotionState.ALERT, "hostile_detected", 0L);
        assertEquals(EmotionState.ALERT, controller.getCurrent());
        int duration = EmotionState.ALERT.getDurationTicks();
        assertFalse(controller.isExpired(duration - 1));
        assertTrue(controller.isExpired(duration));
        controller.tick(duration);
        assertEquals(EmotionState.CALM, controller.getCurrent());
        assertTrue(controller.getLastTransitionCode().contains("emotion:expired:alert"));
    }

    @Test
    void personalityTypeRandomReturnsOneOfFour() {
        EnumSet<PersonalityType> seen = EnumSet.noneOf(PersonalityType.class);
        for (int i = 0; i < 200; i++) {
            PersonalityType pt = PersonalityType.randomPersonality();
            assertNotNull(pt);
            seen.add(pt);
        }
        assertEquals(4, seen.size());
        assertTrue(seen.contains(PersonalityType.BRAVE));
        assertTrue(seen.contains(PersonalityType.CAUTIOUS));
        assertTrue(seen.contains(PersonalityType.CURIOUS));
        assertTrue(seen.contains(PersonalityType.LOYAL));
    }
}
