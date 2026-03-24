package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

final class EnvironmentSystemIntegratorTest {

    @Test
    void environmentSystemTickComposesScheduledAndTemperatureStatuses() {
        List<String> statuses = EnvironmentSystemIntegrator.composeStatusCodesForTest("desert", "rain", 7000L, 64, 3, true);

        assertTrue(statuses.contains("schedule.mine"));
        assertTrue(statuses.contains("activity.gather"));
        assertTrue(statuses.contains("temp.normal") || statuses.contains("temp.seek_shade"));
        assertTrue(statuses.contains("env.rain_farm:bonus=1.5"));
    }

    @Test
    void offIntervalTickReturnsEmpty() {
        assertEquals(List.of(), EnvironmentSystemIntegrator.tickEnvironmentSystem(null, 1L));
    }
}
