package dev.aicompanion.mod.task.learning;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class ExpertiseStatusCodeGeneratorTest {
    @Test
    void testExpertLevelCode() {
        String code = new ExpertiseStatusCodeGenerator().generateStatusCode("mining", 85, "diamond");

        assertEquals("learning:expertise:skill=mining:tier=expert:level=85:milestone=diamond", code);
    }
}
