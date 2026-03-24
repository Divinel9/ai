package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class WeatherBehaviorPolicyTest {

    @Test
    void thunderSeeksShelter() {
        assertTrue(WeatherBehaviorPolicy.shouldSeekShelter(WeatherBehaviorPolicy.WeatherType.THUNDER));
    }

    @Test
    void rainPrefersIndoor() {
        assertTrue(WeatherBehaviorPolicy.shouldPreferIndoor(WeatherBehaviorPolicy.WeatherType.RAIN));
    }

    @Test
    void clearKeepsNormalBehavior() {
        assertFalse(WeatherBehaviorPolicy.shouldSeekShelter(WeatherBehaviorPolicy.WeatherType.CLEAR));
        assertFalse(WeatherBehaviorPolicy.shouldPreferIndoor(WeatherBehaviorPolicy.WeatherType.CLEAR));
    }

    @Test
    void emergencyShelterDecisionRequiresStormAndMissingShelter() {
        assertTrue(WeatherBehaviorPolicy.shouldBuildEmergencyShelter("thunderstorm", false));
        assertFalse(WeatherBehaviorPolicy.shouldBuildEmergencyShelter("clear", false));
        assertFalse(WeatherBehaviorPolicy.shouldBuildEmergencyShelter("thunderstorm", true));
    }

    @Test
    void rainFarmOpportunityRequiresRainAndFarm() {
        assertEquals("env.rain_farm:bonus=1.5", WeatherBehaviorPolicy.detectRainFarmingOpportunity("rain", true).orElseThrow());
        assertTrue(WeatherBehaviorPolicy.detectRainFarmingOpportunity("clear", true).isEmpty());
    }

    @Test
    void thunderstormResponseChangesWithExposure() {
        assertEquals("behavior.seek_shelter", WeatherBehaviorPolicy.handleThunderstorm(false, false));
        assertEquals("env.thunder_danger:avoid_high_ground", WeatherBehaviorPolicy.handleThunderstorm(true, true));
        assertEquals("env.thunder_danger:seek_shelter", WeatherBehaviorPolicy.handleThunderstorm(true, false));
    }
}
