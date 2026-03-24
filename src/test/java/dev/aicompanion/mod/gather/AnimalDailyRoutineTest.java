package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

final class AnimalDailyRoutineTest {
    @Test
    void testGenerateDailyRoutine() {
        AnimalDailyRoutine routine = new AnimalDailyRoutine();

        List<String> tasks = routine.generateDailyRoutine(List.of("primary", "overflow"), 5000L);

        assertEquals(6, tasks.size());
        assertEquals("animal:routine:tasks=6:first=feed:primary", routine.emitCode(tasks));
    }
}
