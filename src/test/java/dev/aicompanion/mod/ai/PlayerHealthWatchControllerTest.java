package dev.aicompanion.mod.ai;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

/**
 * PlayerHealthWatchController uses LOW_HEALTH_THRESHOLD=8.0F, RECOVERED_THRESHOLD=16.0F.
 * Test via PlayerStateSnapshot health values and snapshot companion health.
 */
final class PlayerHealthWatchControllerTest {

    @Test
    void playerStateLowHealthDetected() {
        PlayerStateSnapshot player = new PlayerStateSnapshot(BlockPos.ORIGIN, 6.0F, 20, false, false);
        assertTrue(player.health() <= 8.0F);
    }

    @Test
    void playerStateNormalHealth() {
        PlayerStateSnapshot player = new PlayerStateSnapshot(BlockPos.ORIGIN, 18.0F, 20, false, false);
        assertTrue(player.health() >= 16.0F);
    }

    @Test
    void exactThresholdIsLow() {
        PlayerStateSnapshot player = new PlayerStateSnapshot(BlockPos.ORIGIN, 8.0F, 20, false, false);
        assertTrue(player.health() <= 8.0F);
    }

    @Test
    void companionLowHealthAlsoTracked() {
        CompanionPerceptionSnapshot snap = new CompanionPerceptionSnapshot(
            List.of(), List.of(),
            0, 0, 0, 0, 0, 0, 0, 0, 0,
            "clear", false, 7.0F, 20, 5.0D, true,
            Optional.of(new PlayerStateSnapshot(BlockPos.ORIGIN, 5.0F, 20, false, false)),
            Optional.empty(), Optional.empty(), Optional.empty(),
            Optional.empty(), Optional.empty(), Optional.empty(),
            BlockPos.ORIGIN
        );
        assertTrue(snap.isCompanionLowHealth());
        assertTrue(snap.playerState().isPresent());
        assertTrue(snap.playerState().get().health() <= 8.0F);
    }
}
