package dev.aicompanion.mod.ai;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

/**
 * WeatherReactionController detects rain/thunder state changes.
 * We test via CompanionPerceptionSnapshot's weather-related methods.
 */
final class WeatherReactionControllerTest {

    @Test
    void clearWeatherNotStormy() {
        CompanionPerceptionSnapshot snap = withWeather("clear");
        assertFalse(snap.isStormy());
    }

    @Test
    void thunderWeatherIsStormy() {
        CompanionPerceptionSnapshot snap = withWeather("thunder");
        assertTrue(snap.isStormy());
    }

    @Test
    void rainWeatherNotStormy() {
        CompanionPerceptionSnapshot snap = withWeather("rain");
        assertFalse(snap.isStormy());
    }

    @Test
    void stormyContributesToDangerLevel() {
        CompanionPerceptionSnapshot calm = withWeather("clear");
        CompanionPerceptionSnapshot stormy = withWeather("thunder");
        assertTrue(stormy.dangerLevel() > calm.dangerLevel());
    }

    private static CompanionPerceptionSnapshot withWeather(String weather) {
        return new CompanionPerceptionSnapshot(
            List.of(), List.of(),
            0, 0, 0, 0, 0, 0, 0, 0, 0,
            weather, false, 20.0F, 20, 5.0D, true,
            Optional.empty(), Optional.empty(), Optional.empty(),
            Optional.empty(), Optional.empty(), Optional.empty(),
            Optional.empty(), BlockPos.ORIGIN
        );
    }
}
