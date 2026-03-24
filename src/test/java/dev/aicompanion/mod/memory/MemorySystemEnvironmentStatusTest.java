package dev.aicompanion.mod.memory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class MemorySystemEnvironmentStatusTest {

    @Test
    void recordsEnvironmentStatusAsObservation() {
        MemorySystem memorySystem = new MemorySystem();

        memorySystem.recordEnvironmentStatus("env:biome_detected:desert", 10L, BlockPos.ORIGIN);

        assertEquals(1, memorySystem.countEventsByType(MemoryEventType.OBSERVATION));
    }

    @Test
    void dedupesRecentEnvironmentStatus() {
        MemorySystem memorySystem = new MemorySystem();

        memorySystem.recordEnvironmentStatus("env:weather_policy:prefer_indoor", 10L, BlockPos.ORIGIN);
        memorySystem.recordEnvironmentStatus("env:weather_policy:prefer_indoor", 20L, BlockPos.ORIGIN);

        assertEquals(1, memorySystem.countEventsByType(MemoryEventType.OBSERVATION));
    }

    @Test
    void recordsAgainAfterCooldownWindow() {
        MemorySystem memorySystem = new MemorySystem();

        memorySystem.recordEnvironmentStatus("env:altitude:deep_mining", 10L, BlockPos.ORIGIN);
        memorySystem.recordEnvironmentStatus("env:altitude:deep_mining", 100L, BlockPos.ORIGIN);

        assertEquals(2, memorySystem.countEventsByType(MemoryEventType.OBSERVATION));
    }

    @Test
    void findsLatestEnvironmentStatusByPrefix() {
        MemorySystem memorySystem = new MemorySystem();

        memorySystem.recordEnvironmentStatus("env:weather_policy:prefer_indoor", 10L, BlockPos.ORIGIN);
        memorySystem.recordEnvironmentStatus("env:weather_policy:seek_shelter", 30L, BlockPos.ORIGIN);

        assertEquals(
            "env:weather_policy:seek_shelter",
            memorySystem.findLatestEnvironmentStatus("env:weather_policy:", 35L, 40L).orElseThrow()
        );
    }

    @Test
    void recentObservationPrefixCheckRespectsAgeWindow() {
        MemorySystem memorySystem = new MemorySystem();

        memorySystem.recordEnvironmentStatus("env:underwater:surface_now", 10L, BlockPos.ORIGIN);

        assertTrue(memorySystem.hasRecentObservationSummaryWithPrefix("env:underwater:surface_now", 20L, 20L));
        assertTrue(memorySystem.findLatestObservationSummaryWithPrefix("env:underwater:", 20L, 20L).isPresent());
        assertTrue(memorySystem.findLatestObservationSummaryWithPrefix("env:underwater:", 40L, 10L).isEmpty());
    }
}
