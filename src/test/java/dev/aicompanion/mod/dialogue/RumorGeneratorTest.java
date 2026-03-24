package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.ai.personality.SocialStyle;
import org.junit.jupiter.api.Test;

final class RumorGeneratorTest {
    @Test
    void buildsDangerRumorHint() {
        RumorGenerator generator = new RumorGenerator();
        RumorGenerator.RumorHint hint = generator.generateRumorHint(20L, SocialStyle.ADAPTIVE, "deep_dark", true, false);
        assertEquals("danger", hint.category());
        assertTrue(hint.actionable());
    }
}
