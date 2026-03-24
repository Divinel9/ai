package dev.aicompanion.mod.ai;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

/**
 * NightSafetyController activates when snapshot.isNight() is true.
 * Test night detection via CompanionPerceptionSnapshot.
 */
final class NightSafetyControllerTest {

    @Test
    void nightDetected() {
        CompanionPerceptionSnapshot snap = withNight(true);
        assertTrue(snap.isNight());
    }

    @Test
    void dayNotNight() {
        CompanionPerceptionSnapshot snap = withNight(false);
        assertFalse(snap.isNight());
    }

    @Test
    void nightIncreaseDangerLevel() {
        CompanionPerceptionSnapshot day = withNight(false);
        CompanionPerceptionSnapshot night = withNight(true);
        assertTrue(night.dangerLevel() > day.dangerLevel());
    }

    @Test
    void followsOwnerOnlyWhenTooFarAtNight() {
        assertTrue(NightSafetyController.shouldFollowOwnerForTest(25.0D));
        assertFalse(NightSafetyController.shouldFollowOwnerForTest(16.0D));
    }

    @Test
    void emitsNightSafetySummaryCodes() {
        assertTrue(NightSafetyController.summaryCodeForTest(true).contains("night_safety:follow_owner"));
        assertTrue(NightSafetyController.summaryCodeForTest(false).contains("night_safety:hold_near_owner"));
    }

    private static CompanionPerceptionSnapshot withNight(boolean night) {
        return new CompanionPerceptionSnapshot(
            List.of(), List.of(),
            0, 0, 0, 0, 0, 0, 0, 0, 0,
            "clear", night, 20.0F, 20, 5.0D, true,
            Optional.empty(), Optional.empty(), Optional.empty(),
            Optional.empty(), Optional.empty(), Optional.empty(),
            Optional.empty(), BlockPos.ORIGIN
        );
    }
}
