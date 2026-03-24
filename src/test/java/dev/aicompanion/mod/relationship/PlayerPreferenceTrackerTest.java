package dev.aicompanion.mod.relationship;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.UUID;
import net.minecraft.nbt.NbtCompound;
import org.junit.jupiter.api.Test;

final class PlayerPreferenceTrackerTest {
    @Test
    void countsRepeatedRequestsPerItem() {
        PlayerPreferenceTracker tracker = new PlayerPreferenceTracker();
        UUID playerUuid = UUID.randomUUID();
        tracker.recordRequest(playerUuid, "iron_ore");
        tracker.recordRequest(playerUuid, "iron_ore");
        tracker.recordRequest(playerUuid, "iron_ore");

        assertEquals(3, tracker.getRequestCount(playerUuid, "iron_ore"));
    }

    @Test
    void returnsTopPreferencesByFrequency() {
        PlayerPreferenceTracker tracker = new PlayerPreferenceTracker();
        UUID playerUuid = UUID.randomUUID();
        tracker.recordRequest(playerUuid, "iron_ore");
        tracker.recordRequest(playerUuid, "iron_ore");
        tracker.recordRequest(playerUuid, "diamond");
        tracker.recordRequest(playerUuid, "diamond");
        tracker.recordRequest(playerUuid, "diamond");

        assertEquals("diamond", tracker.getTopPreferences(playerUuid, 2).get(0).getKey());
        assertEquals("iron_ore", tracker.getTopPreferences(playerUuid, 2).get(1).getKey());
    }

    @Test
    void writeReadRoundTripPreservesCounts() {
        PlayerPreferenceTracker tracker = new PlayerPreferenceTracker();
        UUID playerUuid = UUID.randomUUID();
        tracker.recordRequest(playerUuid, "emerald");
        NbtCompound nbt = new NbtCompound();

        tracker.writeNbt(nbt);

        PlayerPreferenceTracker restored = new PlayerPreferenceTracker();
        restored.readNbt(nbt);
        assertEquals(1, restored.getRequestCount(playerUuid, "emerald"));
    }
}
