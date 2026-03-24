package dev.aicompanion.mod.dialogue.context;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class PlayerHabitInferrerTest {
    private final PlayerHabitInferrer inferrer = new PlayerHabitInferrer();

    @Test
    void repeatedMorningHabitIsInferred() {
        inferrer.recordHabit("mine", 6000L);
        inferrer.recordHabit("mine", 6100L);
        inferrer.recordHabit("mine", 6200L);
        assertEquals("mine", inferrer.inferFromHabit(6000L).orElseThrow());
    }

    @Test
    void twoSamplesAreNotEnough() {
        inferrer.recordHabit("mine", 6000L);
        inferrer.recordHabit("mine", 6100L);
        assertTrue(inferrer.inferFromHabit(6000L).isEmpty());
    }

    @Test
    void differentTimeDoesNotMatch() {
        inferrer.recordHabit("mine", 6000L);
        inferrer.recordHabit("mine", 6100L);
        inferrer.recordHabit("mine", 6200L);
        assertTrue(inferrer.inferFromHabit(18000L).isEmpty());
    }
}
