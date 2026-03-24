package dev.aicompanion.mod.voice;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import org.junit.jupiter.api.Test;

final class VoiceReplyRequestTest {
    @Test void testEmotionField() {
        VoiceReplyRequest request = new VoiceReplyRequest(null, null, "ok", "ko-KR", true, VoiceEmotionTone.CALM, EmotionState.ALERT);
        assertEquals(EmotionState.ALERT, request.emotionState());
    }

    @Test void exposesSuggestedVoiceParametersFromEmotion() {
        VoiceReplyRequest request = new VoiceReplyRequest(null, null, "ok", "ko-KR", true, VoiceEmotionTone.CHEERFUL, EmotionState.HAPPY);

        assertTrue(request.suggestedSpeed() > 1.0D);
        assertEquals("alloy", request.suggestedVoice());
    }

    @Test void distinguishesEmotionalRequestsFromCalmRequests() {
        assertTrue(new VoiceReplyRequest(null, null, "ok", "ko-KR", true, VoiceEmotionTone.URGENT, EmotionState.ALERT).isEmotional());
        assertTrue(!new VoiceReplyRequest(null, null, "ok", "ko-KR", true, VoiceEmotionTone.CALM, EmotionState.CALM).isEmotional());
    }

    @Test void extractsPlayerContextTagFromReplyText() {
        VoiceReplyRequest request = new VoiceReplyRequest(
            null,
            null,
            "dialogue:greet:morning|dialogue:player_context:activity=mining|dialogue:player_context:nickname=철수아|dialogue:player_context:gifted=diamond|tone:calm",
            "ko-KR",
            true
        );

        assertEquals(
            "dialogue:player_context:activity=mining,dialogue:player_context:nickname=철수아,dialogue:player_context:gifted=diamond",
            request.contextTag()
        );
    }

    @Test void extractsVoiceRuntimePrefixesIntoContextTag() {
        VoiceReplyRequest request = new VoiceReplyRequest(
            null,
            null,
            "voice:greeting:evening:1|voice:session:turns=2|voice:combat:start|voice:discovery:rare_item:item=loot|dialogue:greet:evening",
            "ko-KR",
            true
        );

        assertEquals(
            "voice:greeting:evening:1,voice:session:turns=2,voice:combat:start,voice:discovery:rare_item:item=loot",
            request.contextTag()
        );
    }
}
