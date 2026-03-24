package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class ApologyGeneratorTest {
    @Test
    void generatesApologyStatus() {
        ApologyGenerator generator = new ApologyGenerator();
        assertTrue(generator.generate("pathing", true).statusCode().contains("pathing"));
    }
}
