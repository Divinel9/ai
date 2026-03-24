package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class EnvironmentStatusBuilderTest {

    @Test
    void buildsDaytimeStatus() {
        assertEquals(
            "env:biome=DESERT:weather=RAIN:time=day:altitude=normal",
            EnvironmentStatusBuilder.build(BiomeDetector.BiomeCategory.DESERT, WeatherBehaviorPolicy.WeatherType.RAIN, 6000L, 64)
        );
    }

    @Test
    void buildsNightDeepStatus() {
        assertEquals(
            "env:biome=NETHER:weather=CLEAR:time=night:altitude=deep_mining",
            EnvironmentStatusBuilder.build(BiomeDetector.BiomeCategory.NETHER, WeatherBehaviorPolicy.WeatherType.CLEAR, 15000L, -10)
        );
    }

    @Test
    void buildsMinimalStatus() {
        assertEquals(
            "env:biome=PLAINS:weather=CLEAR",
            EnvironmentStatusBuilder.buildMinimal(BiomeDetector.BiomeCategory.PLAINS, WeatherBehaviorPolicy.WeatherType.CLEAR)
        );
    }
}
