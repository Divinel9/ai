package dev.aicompanion.mod.relationship;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import net.minecraft.nbt.NbtCompound;
import org.junit.jupiter.api.Test;

final class PlayerActivityTrackerTest {
    @Test
    void returnsDominantActivity() {
        PlayerActivityTracker tracker = new PlayerActivityTracker();
        UUID playerUuid = UUID.randomUUID();
        for (int i = 0; i < 5; i++) tracker.recordActivity(playerUuid, "mining");
        for (int i = 0; i < 2; i++) tracker.recordActivity(playerUuid, "building");

        assertEquals("mining", tracker.getDominantActivity(playerUuid).orElseThrow());
    }

    @Test
    void emptyTrackerHasNoDominantActivity() {
        assertTrue(new PlayerActivityTracker().getDominantActivity(UUID.randomUUID()).isEmpty());
    }

    @Test
    void writeReadRoundTripPreservesActivityCounts() {
        PlayerActivityTracker tracker = new PlayerActivityTracker();
        UUID playerUuid = UUID.randomUUID();
        tracker.recordActivity(playerUuid, "combat");
        NbtCompound nbt = new NbtCompound();

        tracker.writeNbt(nbt);

        PlayerActivityTracker restored = new PlayerActivityTracker();
        restored.readNbt(nbt);
        assertEquals(1, restored.getActivityCounts(playerUuid).get("combat"));
    }
}
