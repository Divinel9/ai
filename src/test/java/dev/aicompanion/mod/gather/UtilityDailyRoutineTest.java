package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class UtilityDailyRoutineTest {
    @Test
    void testGenerateDailyRoutine() {
        UtilityDailyRoutine routine = new UtilityDailyRoutine();
        assertEquals("utility:daily_routine:phase=work:tasks=5", routine.generateDailyRoutine(8000L));
    }
}
