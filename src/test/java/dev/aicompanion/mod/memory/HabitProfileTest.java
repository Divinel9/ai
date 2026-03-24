package dev.aicompanion.mod.memory;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.nbt.NbtCompound;
import org.junit.jupiter.api.Test;

final class HabitProfileTest {

    @Test
    void testHabitRecording() {
        HabitProfile profile = HabitProfile.empty();
        profile.recordHabit("mine", 1000L);
        profile.recordHabit("mine", 2000L);

        assertEquals(2, profile.habitCounts().get("mine")[HabitProfile.HABIT_MORNING]);
    }

    @Test
    void testActivityPrediction() {
        HabitProfile profile = HabitProfile.empty();
        profile.recordHabit("build", 7000L);
        profile.recordHabit("build", 7100L);
        profile.recordHabit("build", 7200L);

        assertEquals("build", profile.predictActivity(8000L));
    }

    @Test
    void roundTripsHabitCounts() {
        HabitProfile profile = HabitProfile.empty();
        profile.recordHabit("gather", 13000L);

        NbtCompound nbt = profile.toNbt();
        HabitProfile restored = HabitProfile.fromNbt(nbt);

        assertEquals("gather", restored.predictActivity(13000L));
    }
}
