package dev.aicompanion.mod.relationship;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import net.minecraft.nbt.NbtCompound;
import org.junit.jupiter.api.Test;

final class LastInteractionTrackerTest {
    @Test
    void returnsElapsedTicksSinceLastInteraction() {
        LastInteractionTracker tracker = new LastInteractionTracker();
        UUID playerUuid = UUID.randomUUID();
        tracker.recordInteraction(playerUuid, 1000L);

        assertEquals(1000L, tracker.getTicksSinceLastInteraction(playerUuid, 2000L));
    }

    @Test
    void detectsLongAbsenceAfterOneMinecraftDay() {
        LastInteractionTracker tracker = new LastInteractionTracker();
        UUID playerUuid = UUID.randomUUID();
        tracker.recordInteraction(playerUuid, 1000L);

        assertTrue(tracker.isLongAbsence(playerUuid, 26_000L));
    }

    @Test
    void staysFalseForShorterAbsence() {
        LastInteractionTracker tracker = new LastInteractionTracker();
        UUID playerUuid = UUID.randomUUID();
        tracker.recordInteraction(playerUuid, 1000L);
        NbtCompound nbt = new NbtCompound();
        tracker.writeNbt(nbt);
        tracker.readNbt(nbt);

        assertFalse(tracker.isLongAbsence(playerUuid, 11_000L));
    }
}
