package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.ai.personality.SocialStyle;
import org.junit.jupiter.api.Test;

final class WeatherCommentaryTest {
    @Test
    void marksStormAsCautionary() {
        WeatherCommentary commentary = new WeatherCommentary();
        WeatherCommentary.WeatherLine line = commentary.comment("thunder", true, true, SocialStyle.ADAPTIVE);
        assertEquals("storm_watch", line.mood());
        assertTrue(line.caution());
    }
}
