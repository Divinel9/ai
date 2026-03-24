package dev.aicompanion.mod.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

final class CompanionEntityTest {
    @Test void testNametagColorByEmotion() {
        CompanionEntity companion = Mockito.mock(CompanionEntity.class, Mockito.CALLS_REAL_METHODS);
        assertEquals(Formatting.GREEN, companion.getEmotionColor(EmotionState.HAPPY));
        assertEquals(Formatting.RED, companion.getEmotionColor(EmotionState.AFRAID));
        assertEquals(Formatting.YELLOW, companion.getEmotionColor(EmotionState.ALERT));
        assertEquals(Formatting.WHITE, companion.getEmotionColor(EmotionState.CALM));
    }

    @Test void testDisplayNameEmotionColor() {
        Text formatted = CompanionEntity.formatDisplayName(Text.literal("Companion"), EmotionState.AFRAID);
        assertEquals(Text.literal("Companion").formatted(Formatting.RED).getStyle(), formatted.getStyle());
    }
}
