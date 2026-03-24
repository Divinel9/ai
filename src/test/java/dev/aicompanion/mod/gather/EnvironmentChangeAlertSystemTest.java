package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

final class EnvironmentChangeAlertSystemTest {

    @Test
    void changeDetectionEmitsBiomeAndWeatherAlerts() {
        EnvironmentChangeAlertSystem system = new EnvironmentChangeAlertSystem();

        List<String> alerts = system.detectChange("plains", "desert", "clear", "rain");

        assertEquals(List.of("env.biome_change:plains->desert", "env.weather_change:clear->rain"), alerts);
    }

    @Test
    void identicalEnvironmentProducesNoAlerts() {
        assertTrue(new EnvironmentChangeAlertSystem().detectChange("plains", "plains", "clear", "clear").isEmpty());
    }
}
