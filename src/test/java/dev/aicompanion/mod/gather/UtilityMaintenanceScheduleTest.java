package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

final class UtilityMaintenanceScheduleTest {
    @Test
    void testScheduleMaintenance() {
        UtilityMaintenanceSchedule schedule = new UtilityMaintenanceSchedule();
        assertEquals("utility:maintenance:systems=2:first=furnace:tick=73000", schedule.scheduleMaintenace(List.of("furnace", "chest"), 1000L));
    }
}
