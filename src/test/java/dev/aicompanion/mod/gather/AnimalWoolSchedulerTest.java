package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class AnimalWoolSchedulerTest {
    @Test
    void testScheduleWoolCollection() {
        AnimalWoolScheduler scheduler = new AnimalWoolScheduler();

        AnimalWoolScheduler.WoolSchedule schedule = scheduler.scheduleWoolCollection(6, 1_000L, 7_500L);

        assertTrue(schedule.ready());
        assertEquals(6, schedule.sheepCount());
        assertEquals(7_500L, schedule.nextCollectionTick());
    }
}
