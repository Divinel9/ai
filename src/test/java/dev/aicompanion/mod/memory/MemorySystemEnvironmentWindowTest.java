package dev.aicompanion.mod.memory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class MemorySystemEnvironmentWindowTest {

    @Test
    void recentEnvironmentStatusesExcludeChangeEvents() {
        MemorySystem memory = new MemorySystem();
        memory.recordEnvironmentStatus("env:light:too_dark", 100L, BlockPos.ORIGIN);
        memory.recordEnvironmentSnapshot("env:biome=PLAINS:weather=CLEAR", 101L, BlockPos.ORIGIN);
        memory.recordEnvironmentSnapshot("env:biome=PLAINS:weather=RAIN", 102L, BlockPos.ORIGIN);

        List<String> statuses = memory.findRecentEnvironmentStatuses(110L, 20L, 10);

        assertEquals(List.of("env:light:too_dark"), statuses);
    }

    @Test
    void recentEnvironmentStatusesRespectAgeWindow() {
        MemorySystem memory = new MemorySystem();
        memory.recordEnvironmentStatus("env:light:too_dark", 10L, BlockPos.ORIGIN);
        memory.recordEnvironmentStatus("env:weather_policy:seek_shelter", 100L, BlockPos.ORIGIN);

        List<String> statuses = memory.findRecentEnvironmentStatuses(110L, 20L, 10);

        assertEquals(List.of("env:weather_policy:seek_shelter"), statuses);
    }

    @Test
    void snapshotEnvironmentStatusSetDeduplicatesSummaries() {
        MemorySystem memory = new MemorySystem();
        memory.recordEnvironmentStatus("env:light:too_dark", 100L, BlockPos.ORIGIN);
        memory.recordEnvironmentStatus("env:light:too_dark", 105L, BlockPos.ORIGIN);
        memory.recordEnvironmentStatus("env:weather_policy:seek_shelter", 106L, BlockPos.ORIGIN);

        Set<String> statuses = memory.snapshotRecentEnvironmentStatusSet(110L, 20L, 10);

        assertEquals(2, statuses.size());
        assertTrue(statuses.contains("env:light:too_dark"));
        assertTrue(statuses.contains("env:weather_policy:seek_shelter"));
    }
}
