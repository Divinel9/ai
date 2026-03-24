package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

final class FarmingLaborSchedulerTest {
    @Test
    void testScheduleFarmTasks() {
        FarmingLaborScheduler scheduler = new FarmingLaborScheduler();
        List<FarmingLaborScheduler.ScheduledFarmTask> tasks = scheduler.scheduleFarmTasks(
            List.of("water_channel", "replant_field", "harvest_wheat"),
            1000L
        );

        assertEquals("harvest_wheat", tasks.get(0).taskType());
        assertEquals(1000L, tasks.get(0).scheduledTick());
        assertEquals(1200L, tasks.get(1).scheduledTick());
        assertEquals(1400L, tasks.get(2).scheduledTick());
    }
}
