package dev.aicompanion.mod.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

/**
 * BiomeChangeDetector tracks biome changes.
 * Test snapshot entity/block lists which carry biome-related context.
 */
final class BiomeChangeDetectorTest {

    @Test
    void emptySnapshotHasNoEntities() {
        CompanionPerceptionSnapshot snap = CompanionPerceptionSnapshot.empty();
        assertTrue(snap.nearbyEntities().isEmpty());
    }

    @Test
    void snapshotWithEntitiesReportsCorrectly() {
        CompanionPerceptionSnapshot snap = new CompanionPerceptionSnapshot(
            List.of("zombie", "creeper"), List.of("chest"),
            2, 0, 0, 0, 0, 0, 0, 0, 0,
            "clear", false, 20.0F, 20, 5.0D, true,
            Optional.empty(), Optional.empty(), Optional.empty(),
            Optional.empty(), Optional.empty(), Optional.empty(),
            Optional.empty(), BlockPos.ORIGIN
        );
        assertEquals(2, snap.nearbyEntities().size());
        assertFalse(snap.nearbyInteractableBlocks().isEmpty());
    }

    @Test
    void emptySnapshotDefaultWeatherIsClear() {
        CompanionPerceptionSnapshot snap = CompanionPerceptionSnapshot.empty();
        assertEquals("clear", snap.weather());
    }
}
