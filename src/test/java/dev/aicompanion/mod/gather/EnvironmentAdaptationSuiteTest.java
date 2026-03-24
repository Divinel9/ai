package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.gather.altitude.AltitudeBehaviorAdapter;
import dev.aicompanion.mod.gather.biome.BiomeBehaviorAdapter;
import dev.aicompanion.mod.gather.biome.DesertPolicy;
import dev.aicompanion.mod.gather.biome.EndPolicy;
import dev.aicompanion.mod.gather.biome.JunglePolicy;
import dev.aicompanion.mod.gather.biome.NetherPolicy;
import dev.aicompanion.mod.gather.biome.SnowPolicy;
import dev.aicompanion.mod.gather.environment.CaveBehavior;
import dev.aicompanion.mod.gather.environment.DeepDarkBehavior;
import dev.aicompanion.mod.gather.environment.EndCityBehavior;
import dev.aicompanion.mod.gather.environment.EnvironmentAdaptationEngine;
import dev.aicompanion.mod.gather.environment.MountainBehavior;
import dev.aicompanion.mod.gather.environment.MushroomIslandBehavior;
import dev.aicompanion.mod.gather.environment.NetherFortressBehavior;
import dev.aicompanion.mod.gather.environment.OceanBehavior;
import dev.aicompanion.mod.gather.environment.OceanMonumentBehavior;
import dev.aicompanion.mod.gather.environment.SwampBehavior;
import dev.aicompanion.mod.gather.environment.UnderwaterBehavior;
import dev.aicompanion.mod.gather.time.TimeBehaviorAdapter;
import dev.aicompanion.mod.gather.weather.WeatherBehaviorAdapter;
import org.junit.jupiter.api.Test;

class EnvironmentAdaptationSuiteTest {
    @Test
    void adaptsToBiomePolicies() {
        assertTrue(BiomeBehaviorAdapter.adaptToBiome("desert").contains("water_bucket"));
        assertTrue(DesertPolicy.getDesertPolicy().contains("sandstone"));
        assertTrue(JunglePolicy.getJunglePolicy().contains("scan=0.5"));
        assertTrue(SnowPolicy.getSnowPolicy().contains("speed=0.7"));
        assertTrue(NetherPolicy.getNetherPolicy().contains("need_fire_resistance"));
        assertTrue(EndPolicy.getEndPolicy().contains("enderman_gaze"));
    }

    @Test
    void adaptsToWeatherTimeAltitudeAndWater() {
        assertTrue(WeatherBehaviorAdapter.adaptToWeather("thunder", true).contains("seek_shelter"));
        assertTrue(TimeBehaviorAdapter.adaptToTime(15000L, true, 1).contains("indoor"));
        assertTrue(AltitudeBehaviorAdapter.adaptToAltitude(-30).contains("mining"));
        assertTrue(UnderwaterBehavior.trackBreathing(5, false).contains("surface_now"));
        assertTrue(CaveBehavior.adaptToCave(3, 20).contains("cautious"));
        assertTrue(OceanMonumentBehavior.adaptToMonument(false, false).contains("need_water_breathing"));
    }

    @Test
    void adaptsToSpecialBiomesAndCompositeEngine() {
        assertTrue(NetherFortressBehavior.adaptToFortress(true).contains("advance"));
        assertTrue(EndCityBehavior.adaptToEndCity(false).contains("shield"));
        assertTrue(MushroomIslandBehavior.adaptToMushroomIsland().contains("is_safe"));
        assertTrue(OceanBehavior.adaptToOcean(true, 20).contains("boat"));
        assertTrue(SwampBehavior.adaptToSwamp().contains("slime"));
        assertTrue(MountainBehavior.adaptToMountain(220).contains("fall_max"));
        assertTrue(DeepDarkBehavior.adaptToDeepDark(true).contains("quiet_move"));
        assertTrue(EnvironmentAdaptationEngine.adapt("nether", "clear", 6000L, 15, 3).contains("mode=mining"));
    }
}
