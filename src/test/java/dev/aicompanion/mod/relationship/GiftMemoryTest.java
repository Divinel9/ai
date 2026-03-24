package dev.aicompanion.mod.relationship;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import net.minecraft.nbt.NbtCompound;
import org.junit.jupiter.api.Test;

final class GiftMemoryTest {
    @Test
    void recordsGiftPerPlayer() {
        GiftMemory memory = new GiftMemory();
        UUID playerUuid = UUID.randomUUID();
        memory.recordGift(playerUuid, "diamond", 1, 100L);

        assertEquals(1, memory.getGifts(playerUuid).size());
    }

    @Test
    void detectsPreviouslyReceivedGift() {
        GiftMemory memory = new GiftMemory();
        UUID playerUuid = UUID.randomUUID();
        memory.recordGift(playerUuid, "diamond", 1, 100L);

        assertTrue(memory.hasReceivedGift(playerUuid, "diamond"));
    }

    @Test
    void writeReadRoundTripPreservesGiftRecords() {
        GiftMemory memory = new GiftMemory();
        UUID playerUuid = UUID.randomUUID();
        memory.recordGift(playerUuid, "emerald", 2, 200L);
        NbtCompound nbt = new NbtCompound();

        memory.writeNbt(nbt);

        GiftMemory restored = new GiftMemory();
        restored.readNbt(nbt);
        assertEquals(1, restored.getGifts(playerUuid).size());
    }
}
