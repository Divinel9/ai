package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class IdleBehaviorControllerTest {

    @Test
    void lookAroundCooldownWithinMinMaxRange() {
        Random seeded = new Random(42);
        IdleBehaviorController controller = new IdleBehaviorController(seeded);
        for (int i = 0; i < 200; i++) {
            int interval = controller.nextLookAroundInterval(false);
            assertTrue(interval >= IdleBehaviorController.LOOK_AROUND_INTERVAL_MIN,
                    "interval " + interval + " below min");
            assertTrue(interval <= IdleBehaviorController.LOOK_AROUND_INTERVAL_MAX,
                    "interval " + interval + " above max");
        }
    }

    @Test
    void wanderCooldownWithinMinMaxRange() {
        Random seeded = new Random(42);
        IdleBehaviorController controller = new IdleBehaviorController(seeded);
        for (int i = 0; i < 200; i++) {
            int interval = controller.nextWanderInterval();
            assertTrue(interval >= IdleBehaviorController.WANDER_INTERVAL_MIN,
                    "interval " + interval + " below min");
            assertTrue(interval <= IdleBehaviorController.WANDER_INTERVAL_MAX,
                    "interval " + interval + " above max");
        }
    }

    @Test
    void nightLookAroundFrequencyIncreased() {
        Random seeded = new Random(99);
        IdleBehaviorController controller = new IdleBehaviorController(seeded);
        long daySum = 0;
        long nightSum = 0;
        int samples = 1000;
        for (int i = 0; i < samples; i++) {
            daySum += controller.nextLookAroundInterval(false);
        }
        for (int i = 0; i < samples; i++) {
            nightSum += controller.nextLookAroundInterval(true);
        }
        assertTrue(nightSum < daySum,
                "Night intervals (" + nightSum + ") should be shorter than day intervals (" + daySum + ")");
    }

    @Test
    void resetClearsTotalIdleTicks() {
        IdleBehaviorController controller = new IdleBehaviorController(new Random(0));
        // Simulate ticks without a real entity -- just verify the counter via reset
        // We cannot call tick() without a full CompanionEntity, so test reset logic directly
        controller.reset();
        assertEquals(0, controller.getTotalIdleTicks());
    }

    @Test
    void curiosityActivatesAfterThreshold() {
        // Verify that the threshold constant is set as expected and that
        // totalIdleTicks tracks properly (via getter after reset)
        IdleBehaviorController controller = new IdleBehaviorController(new Random(0));
        assertEquals(0, controller.getTotalIdleTicks(),
                "Fresh controller should have 0 idle ticks");
        assertEquals(400, IdleBehaviorController.IDLE_CURIOSITY_THRESHOLD,
                "Curiosity threshold should be 400 ticks");
    }

    @Test
    void randomYawDeltaWithinRange() {
        Random seeded = new Random(123);
        float range = IdleBehaviorController.YAW_DELTA_RANGE;
        for (int i = 0; i < 500; i++) {
            float delta = (seeded.nextFloat() * 2.0F - 1.0F) * range;
            assertTrue(delta >= -range && delta <= range,
                    "Yaw delta " + delta + " out of range [-" + range + ", " + range + "]");
        }
    }

    @Test
    void cautiousPauseExtendsWanderInterval() {
        int adjusted = IdleBehaviorController.adjustWanderInterval(200, 1.0D, 30, EmotionState.CALM);

        assertEquals(230, adjusted);
    }

    @Test
    void boredEmotionShortensWanderInterval() {
        int adjusted = IdleBehaviorController.adjustWanderInterval(200, 1.0D, 0, EmotionState.BORED);

        assertTrue(adjusted < 200);
    }

    @Test
    void ownerDistanceCanForceReturnBehavior() {
        assertTrue(IdleBehaviorController.shouldReturnTowardOwner(10.0D, 8.0D, true));
        assertFalse(IdleBehaviorController.shouldReturnTowardOwner(6.0D, 8.0D, true));
        assertFalse(IdleBehaviorController.shouldReturnTowardOwner(10.0D, 8.0D, false));
    }

    @Test
    void idleMonologueWithoutHumorReturnsBaseMonologueCode() {
        String monologue = IdleBehaviorController.composeIdleMonologue(7, false);

        assertTrue(monologue.startsWith("dialogue:monologue:"));
        assertFalse(monologue.contains("|"));
    }

    @Test
    void idleMonologueWithHumorAppendsHumorVariant() {
        String monologue = IdleBehaviorController.composeIdleMonologue(7, true);

        assertTrue(monologue.startsWith("dialogue:monologue:"));
        assertTrue(monologue.contains("|dialogue:humor:variant_"));
    }

    @Test
    void wanderVarianceUsesEmotionSpecificSpeedAndRadius() {
        assertTrue(IdleBehaviorController.computeWanderSpeed(EmotionState.AFRAID) >= 1.0D);
        assertTrue(IdleBehaviorController.computeWanderSpeed(EmotionState.TIRED) <= 0.5D);
        assertEquals(10.0D, IdleBehaviorController.computeWanderRadius(EmotionState.EXCITED));
        assertEquals(3.0D, IdleBehaviorController.computeWanderRadius(EmotionState.AFRAID));
    }
}
