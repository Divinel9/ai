package dev.aicompanion.mod.observation.scanner;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class PassiveMobMigrationTrackerTest {
    @Test
    void testCowHerdMigration() {
        PassiveMobMigrationTracker.MigrationEvent event = PassiveMobMigrationTracker.trackMigration(
            "cow",
            List.of(new BlockPos(0, 64, 0), new BlockPos(1, 64, 0)),
            List.of(new BlockPos(12, 64, 0), new BlockPos(13, 64, 0)),
            PassiveMobMigrationTracker.MIGRATION_WINDOW_TICKS);

        assertTrue(event.distanceMoved() >= 8.0D);
    }
}
