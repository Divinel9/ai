package dev.aicompanion.mod.voice;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import org.junit.jupiter.api.Test;

final class VoiceEmotionToneTest {
    @Test
    void urgentInstructionSuffixIsPresent() {
        assertFalse(VoiceEmotionTone.URGENT.instructionSuffix().isBlank());
    }

    @Test
    void replyRequestDefaultsNullToneToCalm() {
        VoiceReplyRequest request = new VoiceReplyRequest(null, null, "알겠어", "ko-KR", true, null);

        assertEquals(VoiceEmotionTone.CALM, request.emotionTone());
    }

    @Test
    void toneSuffixesRemainDistinct() {
        assertNotEquals(VoiceEmotionTone.CHEERFUL.instructionSuffix(), VoiceEmotionTone.WORRIED.instructionSuffix());
        assertNotEquals(VoiceEmotionTone.WORRIED.instructionSuffix(), VoiceEmotionTone.TIRED.instructionSuffix());
    }
}
