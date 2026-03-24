package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.config.CompanionConfig;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

final class LlmProviderConfigTest {
    @AfterEach
    void clearProperties() {
        System.clearProperty("llm.provider");
    }

    @Test
    void fallsBackToSavedCompanionConfigProviderWhenNoOverridesExist() {
        CompanionConfig original = CompanionConfig.get().copy();
        CompanionConfig updated = original.copy();
        updated.setLlmProvider("NONE");
        CompanionConfig.apply(updated);

        try {
            LlmProviderConfig config = LlmProviderConfig.load();

            assertEquals(LlmProviderConfig.Provider.NONE, config.provider());
            assertTrue(config.isNone());
        } finally {
            CompanionConfig.apply(original);
        }
    }
}
