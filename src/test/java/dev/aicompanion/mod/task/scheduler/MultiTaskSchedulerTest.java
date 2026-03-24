package dev.aicompanion.mod.task.scheduler;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

final class MultiTaskSchedulerTest {
    private final MultiTaskScheduler scheduler = new MultiTaskScheduler();

    @Test
    void higherPriorityComesFirst() {
        List<TaskEntry> scheduled = scheduler.schedule(List.of(
            new TaskEntry("a", 3, 100),
            new TaskEntry("b", 1, 100),
            new TaskEntry("c", 2, 100)
        ));
        assertEquals(List.of("a", "c", "b"), scheduled.stream().map(TaskEntry::id).toList());
    }

    @Test
    void samePriorityUsesShorterEstimateFirst() {
        List<TaskEntry> scheduled = scheduler.schedule(List.of(new TaskEntry("slow", 2, 300), new TaskEntry("fast", 2, 100)));
        assertEquals("fast", scheduled.getFirst().id());
    }

    @Test
    void emptyListStaysEmpty() {
        assertTrue(scheduler.schedule(List.of()).isEmpty());
    }

    @Test
    void fairnessBoostsStarvedPlayerTasks() {
        List<TaskEntry> scheduled = scheduler.scheduleFair(List.of(
            new TaskEntry("owner-task", 2, 100, java.util.Map.of("player", "owner", "createdTick", "150")),
            new TaskEntry("guest-task", 2, 100, java.util.Map.of("player", "guest", "createdTick", "0"))
        ), 200L);
        assertEquals("guest-task", scheduled.get(0).id());
        assertEquals("guest-task", scheduler.getNextFair(scheduled, 200L).id());
    }

    @Test
    void snapshotIterationRecoversFromBrokenTaskList() {
        List<TaskEntry> broken = new java.util.AbstractList<>() {
            @Override
            public TaskEntry get(int index) {
                throw new java.util.ConcurrentModificationException("broken");
            }

            @Override
            public int size() {
                return 1;
            }
        };
        assertTrue(scheduler.schedule(broken).isEmpty());
    }
}
