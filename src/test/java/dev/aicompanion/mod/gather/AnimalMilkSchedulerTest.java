package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class AnimalMilkSchedulerTest {
    @Test
    void testScheduleMilkCollection() {
        AnimalMilkScheduler scheduler = new AnimalMilkScheduler();

        AnimalMilkScheduler.MilkSchedule schedule = scheduler.scheduleMilkCollection(4, 1_000L, 7_500L);

        assertTrue(schedule.ready());
        assertEquals(4, schedule.cowCount());
        assertEquals(7_500L, schedule.nextCollectionTick());
    }
}
