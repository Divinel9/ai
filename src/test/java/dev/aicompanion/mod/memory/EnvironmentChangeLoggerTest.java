package dev.aicompanion.mod.memory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class EnvironmentChangeLoggerTest {

    @Test
    void biomeChangeIsDetectedAndRecorded() {
        MemorySystem memorySystem = new MemorySystem();

        memorySystem.recordEnvironmentSnapshot("env:biome=PLAINS:weather=CLEAR:time=day:altitude=normal", 10L, BlockPos.ORIGIN);
        memorySystem.recordEnvironmentSnapshot("env:biome=DESERT:weather=CLEAR:time=day:altitude=normal", 20L, BlockPos.ORIGIN);

        assertEquals(1, memorySystem.findRecentEnvironmentChanges(10).size());
    }

    @Test
    void identicalEnvironmentDoesNotCountAsChanged() {
        MemorySystem memorySystem = new MemorySystem();

        assertFalse(memorySystem.hasEnvironmentChanged("env:biome=PLAINS:weather=CLEAR", "env:biome=PLAINS:weather=CLEAR"));
    }

    @Test
    void keepsOnlyTenRecentChanges() {
        MemorySystem memorySystem = new MemorySystem();
        for (int i = 0; i < 12; i++) {
            memorySystem.recordEnvironmentSnapshot("env:biome=PLAINS:weather=CLEAR:time=day:altitude=normal", i * 20L, BlockPos.ORIGIN);
            memorySystem.recordEnvironmentSnapshot("env:biome=DESERT:weather=CLEAR:time=day:altitude=normal:" + i, i * 20L + 1L, BlockPos.ORIGIN);
        }

        assertEquals(10, memorySystem.findRecentEnvironmentChanges(20).size());
        assertTrue(memorySystem.findRecentEnvironmentChanges(20).getFirst().summary().startsWith("env:change:"));
    }
}
