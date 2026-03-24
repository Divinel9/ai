package dev.aicompanion.mod.voice;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import org.junit.jupiter.api.Test;

final class VoiceEmotionToneExtendedTest {
    @Test void sadHasInstruction() { assertFalse(VoiceEmotionTone.SAD.instructionSuffix().isBlank()); }
    @Test void excitedHasInstruction() { assertFalse(VoiceEmotionTone.EXCITED.instructionSuffix().isBlank()); }
    @Test void allInstructionsDiffer() { assertNotEquals(VoiceEmotionTone.SAD.instructionSuffix(), VoiceEmotionTone.EXCITED.instructionSuffix()); }
}
