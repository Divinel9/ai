package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class CommandModifierExtractorTest {
    @Test
    void testModifierExtraction() {
        CommandModifierExtractor extractor = new CommandModifierExtractor();
        assertEquals(CommandModifierExtractor.MODIFIER_FAST, extractor.extractModifier("빨리 캐"));
        assertEquals(CommandModifierExtractor.MODIFIER_CAREFUL, extractor.extractModifier("조심히 가"));
    }

    @Test
    void testModifierApplication() {
        CommandModifierExtractor.ModifierProfile profile = new CommandModifierExtractor().applyModifier(CommandModifierExtractor.MODIFIER_CAREFUL);
        assertEquals(CommandModifierExtractor.CAREFUL_SPEED_MULTIPLIER, profile.speedMultiplier());
        assertEquals(CommandModifierExtractor.CAREFUL_ACCURACY_BONUS, profile.accuracyBonus());
    }
}
