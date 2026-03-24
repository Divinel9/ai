package dev.aicompanion.mod.ai.emotion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class EmotionTriggerTest {
    @Test void lowHealthRequestsAfraid() { assertEquals(EmotionState.AFRAID, new HealthEmotionTrigger().evaluate(0.25D).orElseThrow()); }
    @Test void testLowHealthAfraid() { assertEquals(EmotionState.AFRAID, new HealthEmotionTrigger().checkLowHealth(0.29F).orElseThrow().state()); }
    @Test void testHealthRecoveryHappy() {
        HealthEmotionTrigger.EmotionTransition transition = new HealthEmotionTrigger().checkHealthRecovery(0.81F).orElseThrow();
        assertEquals(EmotionState.HAPPY, transition.state());
        assertEquals(600, transition.durationTicks());
    }
    @Test void hostilesRequestAlert() { assertEquals(EmotionState.ALERT, new HostileDetectionTrigger().evaluate(3).orElseThrow()); }
    @Test void testHostileDetectionAlert() { assertEquals(EmotionState.ALERT, new HostileDetectionTrigger().checkHostilePresence(1).orElseThrow()); }
    @Test void testOverwhelmingHostilesAfraid() { assertEquals(EmotionState.AFRAID, new HostileDetectionTrigger().checkOverwhelmingHostiles(3).orElseThrow()); }
    @Test void idleThresholdRequestsBored() { assertEquals(EmotionState.BORED, new IdleBoredTrigger().evaluate(6000L).orElseThrow()); }
    @Test void testIdleBored() { assertEquals(EmotionState.BORED, new IdleBoredTrigger().checkIdleDuration(6000L).orElseThrow()); }
    @Test void workThresholdRequestsTired() { assertEquals(EmotionState.TIRED, new WorkFatigueTrigger().evaluate(600L).orElseThrow()); }
    @Test void testWorkFatigueTired() { assertEquals(EmotionState.TIRED, new WorkFatigueTrigger().checkWorkFatigue(600L).orElseThrow()); }
    @Test void testTaskCompleteExcited() {
        TaskCompleteTrigger.EmotionTransition transition = new TaskCompleteTrigger().onTaskComplete();
        assertEquals(EmotionState.EXCITED, transition.state());
        assertEquals(1200, transition.durationTicks());
    }
    @Test void stabilizerReturnsCalmAfterEnoughTime() { assertTrue(new EmotionStabilizer().tick(5.0D, 1200L).isEmpty()); }
    @Test void testPlayerProximityCalm() { assertEquals(EmotionState.CALM, new EmotionStabilizer().checkPlayerProximityCalm(2400L).orElseThrow()); }
}
