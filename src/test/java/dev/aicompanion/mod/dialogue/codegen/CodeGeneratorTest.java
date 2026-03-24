package dev.aicompanion.mod.dialogue.codegen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.config.CompanionConfig;
import org.junit.jupiter.api.Test;

final class CodeGeneratorTest {
    @Test
    void generateCodeCachesDeterministicTemplates() {
        CompanionConfig config = CompanionConfig.get();
        boolean previous = config.isDynamicCodeGenerationEnabled();
        config.setDynamicCodeGenerationEnabled(true);
        try {
            CodeGenerator generator = new CodeGenerator();
            GeneratedCode first = generator.generateCode("danger nearby", "warn player");
            GeneratedCode second = generator.generateCode("danger nearby", "warn player");

            assertTrue(first.validated());
            assertEquals(first.sourceCode(), second.sourceCode());
            assertTrue(generator.statusSnapshot().get("dialogue_codegen_status").contains("cache_hit"));
        } finally {
            config.setDynamicCodeGenerationEnabled(previous);
        }
    }

    @Test
    void disabledConfigSkipsGeneration() {
        CompanionConfig config = CompanionConfig.get();
        boolean previous = config.isDynamicCodeGenerationEnabled();
        config.setDynamicCodeGenerationEnabled(false);
        try {
            CodeGenerator generator = new CodeGenerator();
            GeneratedCode generatedCode = generator.generateCode("unknown situation", "unknown objective");

            assertFalse(generatedCode.validated());
            assertEquals("dialogue:codegen:disabled", generator.statusSnapshot().get("dialogue_codegen_status"));
        } finally {
            config.setDynamicCodeGenerationEnabled(previous);
        }
    }
}
