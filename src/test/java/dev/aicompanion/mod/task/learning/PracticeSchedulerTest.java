package dev.aicompanion.mod.task.learning;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import org.junit.jupiter.api.Test;

final class PracticeSchedulerTest {
    @Test
    void testForgottenSkillSuggested() {
        String suggestion = new PracticeScheduler()
            .suggestPractice(Map.of("mining", 20, "building", 60), Map.of("mining", 0L, "building", 35000L), 40000L)
            .orElseThrow();

        assertEquals("learning:practice:skill=mining:level=20", suggestion);
    }
}
