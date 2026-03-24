package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

final class EnvironmentStatusResolverTest {

    @Test
    void composeIncludesBiomeWeatherAndTimePolicies() {
        List<String> statuses = EnvironmentStatusResolver.composeStatuses(
            BiomeDetector.BiomeCategory.DESERT,
            WeatherBehaviorPolicy.WeatherType.RAIN,
            6000L,
            70,
            false,
            12,
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            Optional.empty()
        );

        assertTrue(statuses.contains("env:biome_detected:desert"));
        assertTrue(statuses.contains("env:weather_policy:prefer_indoor"));
        assertTrue(statuses.contains("env:time_policy:outdoor"));
        assertTrue(statuses.contains("schedule.mine"));
    }

    @Test
    void composeIncludesAltitudeAndHazards() {
        List<String> statuses = EnvironmentStatusResolver.composeStatuses(
            BiomeDetector.BiomeCategory.NETHER,
            WeatherBehaviorPolicy.WeatherType.CLEAR,
            15000L,
            -20,
            false,
            2,
            Optional.empty(),
            Optional.of("env:hazard:lava_nearby"),
            Optional.empty(),
            Optional.empty(),
            Optional.of("env:light:too_dark"),
            Optional.empty(),
            Optional.empty()
        );

        assertTrue(statuses.contains("env:altitude:deep_mining"));
        assertTrue(statuses.contains("altitude.lava_caution"));
        assertTrue(statuses.contains("env:hazard:lava_nearby"));
        assertTrue(statuses.contains("env:light:too_dark"));
        assertTrue(statuses.contains("temp.seek_warmth"));
    }

    @Test
    void composeIncludesSurfaceWarnings() {
        List<String> statuses = EnvironmentStatusResolver.composeStatuses(
            BiomeDetector.BiomeCategory.SNOW,
            WeatherBehaviorPolicy.WeatherType.CLEAR,
            0L,
            90,
            true,
            5,
            Optional.of("env:underwater:surface_now"),
            Optional.empty(),
            Optional.of("env:surface:ice_slippery"),
            Optional.of("env:surface:snow_slow"),
            Optional.of("env:light:mob_spawn_risk"),
            Optional.of("env:hazard:falling_block_above"),
            Optional.of("env:water:flowing:north")
        );

        assertTrue(statuses.contains("env:surface:ice_slippery"));
        assertTrue(statuses.contains("env:surface:snow_slow"));
        assertTrue(statuses.contains("env:hazard:falling_block_above"));
        assertTrue(statuses.contains("safety.underground:torch"));
    }

    @Test
    void temperatureSimulationAccountsForBiomeAndAltitude() {
        assertEquals(30, EnvironmentStatusResolver.simulateTemperature("desert", 6000L, 100));
        assertEquals(-8, EnvironmentStatusResolver.simulateTemperature("snowy_plains", 18000L, 0));
    }

    @Test
    void temperatureBehaviorUsesThresholds() {
        assertEquals("temp.seek_shade", EnvironmentStatusResolver.getTemperatureBehavior(40));
        assertEquals("temp.seek_warmth", EnvironmentStatusResolver.getTemperatureBehavior(0));
        assertEquals("temp.normal", EnvironmentStatusResolver.getTemperatureBehavior(20));
    }
}
