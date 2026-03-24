package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.aicompanion.mod.ai.personality.SocialStyle;
import org.junit.jupiter.api.Test;

final class AdviceGeneratorTest {
    @Test
    void buildsAdviceBundleCategory() {
        AdviceGenerator generator = new AdviceGenerator();
        AdviceGenerator.AdviceBundle bundle = generator.generateAdviceBundle(20L, 0.2F, false, false, false, true, SocialStyle.ADAPTIVE);
        assertEquals("health", bundle.category());
    }
}
