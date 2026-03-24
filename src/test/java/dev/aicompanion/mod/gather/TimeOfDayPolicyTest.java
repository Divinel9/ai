package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class TimeOfDayPolicyTest {

    @Test
    void middayIsOutdoor() {
        assertTrue(TimeOfDayPolicy.isDaytime(6000L));
        assertEquals("env:time_policy:outdoor", TimeOfDayPolicy.getPolicy(6000L));
    }

    @Test
    void nightIsIndoorAlert() {
        assertFalse(TimeOfDayPolicy.isDaytime(15000L));
        assertEquals("env:time_policy:indoor_alert", TimeOfDayPolicy.getPolicy(15000L));
    }

    @Test
    void zeroTickCountsAsDay() {
        assertTrue(TimeOfDayPolicy.isDaytime(0L));
    }

    @Test
    void scheduledTaskChangesAcrossDayCycle() {
        assertEquals("schedule.build", TimeOfDayPolicy.getScheduledTask(1000L));
        assertEquals("schedule.mine", TimeOfDayPolicy.getScheduledTask(7000L));
        assertEquals("schedule.organize", TimeOfDayPolicy.getScheduledTask(14000L));
        assertEquals("schedule.craft", TimeOfDayPolicy.getScheduledTask(22000L));
    }

    @Test
    void surfaceActivityCombinesWeatherTimeAndBiome() {
        assertEquals("activity.rest", TimeOfDayPolicy.planSurfaceActivity("thunder", 6000L, "plains"));
        assertEquals("activity.explore", TimeOfDayPolicy.planSurfaceActivity("clear", 6000L, "jungle"));
        assertEquals("activity.gather", TimeOfDayPolicy.planSurfaceActivity("clear", 6000L, "desert"));
    }
}
