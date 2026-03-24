package dev.aicompanion.mod.gather.inventory;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class LoadoutManagerTest {
    @Test
    void miningLoadoutIncludesPickaxeTorchAndFood() {
        String status = LoadoutManager.prepareLoadout("mining");

        assertTrue(status.contains("pickaxe"));
        assertTrue(status.contains("torch"));
        assertTrue(status.contains("food"));
    }
}
