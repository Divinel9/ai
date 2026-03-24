package dev.aicompanion.mod.task.learning;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import org.junit.jupiter.api.Test;

final class PrerequisiteSkillCheckerTest {
    @Test
    void testMissingPrerequisite() {
        var missing = new PrerequisiteSkillChecker().checkPrerequisites("mining", Map.of("tool_use", 10));

        assertEquals("tool_use", missing.getFirst());
    }
}
