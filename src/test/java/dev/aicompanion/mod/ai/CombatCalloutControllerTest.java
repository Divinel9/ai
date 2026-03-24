package dev.aicompanion.mod.ai;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

/**
 * CombatCalloutController uses HALF_HEALTH=10.0F, LOW_HEALTH=6.0F.
 * Test health threshold detection via snapshot helper methods.
 */
final class CombatCalloutControllerTest {

    @Test
    void lowHealthThresholdDetected() {
        CompanionPerceptionSnapshot snap = withHealth(5.0F);
        assertTrue(snap.isCompanionLowHealth());
    }

    @Test
    void normalHealthNotLow() {
        CompanionPerceptionSnapshot snap = withHealth(15.0F);
        assertFalse(snap.isCompanionLowHealth());
    }

    @Test
    void exactBoundaryHealthIsLow() {
        CompanionPerceptionSnapshot snap = withHealth(8.0F);
        assertTrue(snap.isCompanionLowHealth());
    }

    @Test
    void lowHealthIncreaseDangerLevel() {
        CompanionPerceptionSnapshot healthy = withHealth(20.0F);
        CompanionPerceptionSnapshot hurt = withHealth(5.0F);
        assertTrue(hurt.dangerLevel() > healthy.dangerLevel());
    }

    private static CompanionPerceptionSnapshot withHealth(float health) {
        return new CompanionPerceptionSnapshot(
            List.of(), List.of(),
            0, 0, 0, 0, 0, 0, 0, 0, 0,
            "clear", false, health, 20, 5.0D, true,
            Optional.empty(), Optional.empty(), Optional.empty(),
            Optional.empty(), Optional.empty(), Optional.empty(),
            Optional.empty(), BlockPos.ORIGIN
        );
    }
}
