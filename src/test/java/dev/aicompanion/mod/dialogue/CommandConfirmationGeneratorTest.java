package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class CommandConfirmationGeneratorTest {
    @Test
    void testConfirmationGeneration() {
        CommandConfirmationGenerator generator = new CommandConfirmationGenerator();
        assertTrue(generator.generateConfirmation("나무 캐기", 0.5D).startsWith(CommandConfirmationGenerator.CONFIRM_CODE));
    }
}
