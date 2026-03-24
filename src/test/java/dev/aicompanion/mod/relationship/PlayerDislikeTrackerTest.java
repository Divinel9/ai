package dev.aicompanion.mod.relationship;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import net.minecraft.nbt.NbtCompound;
import org.junit.jupiter.api.Test;

final class PlayerDislikeTrackerTest {
    @Test
    void recordsDislikedCanonicalId() {
        PlayerDislikeTracker tracker = new PlayerDislikeTracker();
        UUID playerUuid = UUID.randomUUID();
        tracker.recordDislike(playerUuid, "cobblestone");

        assertTrue(tracker.isDisliked(playerUuid, "cobblestone"));
    }

    @Test
    void missingCanonicalIdIsNotDisliked() {
        assertFalse(new PlayerDislikeTracker().isDisliked(UUID.randomUUID(), "dirt"));
    }

    @Test
    void writeReadRoundTripPreservesDislikes() {
        PlayerDislikeTracker tracker = new PlayerDislikeTracker();
        UUID playerUuid = UUID.randomUUID();
        tracker.recordDislike(playerUuid, "sand");
        NbtCompound nbt = new NbtCompound();

        tracker.writeNbt(nbt);

        PlayerDislikeTracker restored = new PlayerDislikeTracker();
        restored.readNbt(nbt);
        assertTrue(restored.isDisliked(playerUuid, "sand"));
    }
}
