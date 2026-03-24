package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class PlayerNameMemoryTest {
    @Test
    void remembersFamiliarAddressAtHighTrust() {
        PlayerNameMemory memory = new PlayerNameMemory();
        PlayerNameMemory.NameProfile profile = memory.remember("uuid-1", "Alex Miner", 90);
        assertEquals("Alex Miner", profile.addressForm());
        assertTrue(profile.familiar());
    }
}
