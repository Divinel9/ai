package dev.aicompanion.mod.voice;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class VoiceRepeatPreventerTest {
    @Test
    void blocksImmediateRepeat() {
        VoiceRepeatPreventer preventer = new VoiceRepeatPreventer();
        assertTrue(preventer.allow("status").shouldSpeak());
        assertFalse(preventer.allow("status").shouldSpeak());
    }
}
