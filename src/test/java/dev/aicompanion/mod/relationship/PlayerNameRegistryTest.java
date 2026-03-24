package dev.aicompanion.mod.relationship;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import net.minecraft.nbt.NbtCompound;
import org.junit.jupiter.api.Test;

final class PlayerNameRegistryTest {
    @Test
    void returnsRegisteredName() {
        PlayerNameRegistry registry = new PlayerNameRegistry();
        UUID playerUuid = UUID.randomUUID();
        registry.register(playerUuid, "Steve");

        assertEquals("Steve", registry.getName(playerUuid).orElseThrow());
    }

    @Test
    void missingPlayerReturnsEmpty() {
        PlayerNameRegistry registry = new PlayerNameRegistry();

        assertTrue(registry.getName(UUID.randomUUID()).isEmpty());
    }

    @Test
    void writeAndReadNbtPreservesNames() {
        PlayerNameRegistry registry = new PlayerNameRegistry();
        UUID playerUuid = UUID.randomUUID();
        registry.register(playerUuid, "Alex");
        NbtCompound nbt = new NbtCompound();
        registry.writeNbt(nbt);

        PlayerNameRegistry restored = new PlayerNameRegistry();
        restored.readNbt(nbt);

        assertEquals("Alex", restored.getName(playerUuid).orElseThrow());
    }
}
