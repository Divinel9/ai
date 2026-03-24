package dev.aicompanion.mod.voice;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.ai.emotion.EmotionState;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

final class VoiceSystemIntegratorTest {
    @Test void testFullPipeline() {
        VoiceSystemIntegrator integrator = new VoiceSystemIntegrator();
        VoiceReplyRequest request = new VoiceReplyRequest(null, null, "안녕", "ko-KR", true, VoiceEmotionTone.CHEERFUL, EmotionState.HAPPY);
        assertTrue(integrator.processVoiceRequest(request).isPresent());
        assertEquals(1, integrator.getActiveVoiceCount());
        assertEquals("voice:system:busy", integrator.getSystemStatus());
    }

    @Test void testCancelAll() {
        VoiceSystemIntegrator integrator = new VoiceSystemIntegrator();
        integrator.processVoiceRequest(new VoiceReplyRequest(null, null, "안녕", "ko-KR", true));
        integrator.cancelAll();
        assertEquals(0, integrator.getActiveVoiceCount());
        assertEquals("voice:system:ready", integrator.getSystemStatus());
    }

    @Test void includesEmotionVariantInGeneratedPayload() {
        VoiceSystemIntegrator integrator = new VoiceSystemIntegrator();
        byte[] payload = integrator.processVoiceRequest(
            new VoiceReplyRequest(null, null, "위험해", "ko-KR", true, VoiceEmotionTone.URGENT, EmotionState.ALERT)
        ).orElseThrow();

        String decoded = new String(payload, StandardCharsets.UTF_8);
        assertTrue(decoded.contains("|"));
        assertTrue(decoded.contains("경계") || decoded.contains("긴장") || decoded.contains("날카로운"));
    }

    @Test void includesSuggestedSpeedAndVoiceHintInPayload() {
        VoiceSystemIntegrator integrator = new VoiceSystemIntegrator();
        byte[] payload = integrator.processVoiceRequest(
            new VoiceReplyRequest(null, null, "좋아", "ko-KR", true, VoiceEmotionTone.CHEERFUL, EmotionState.HAPPY)
        ).orElseThrow();

        String decoded = new String(payload, StandardCharsets.UTF_8);
        assertTrue(decoded.contains("|1.05|"));
        assertTrue(decoded.contains("|alloy|"));
    }

    @Test void includesEmotionalFlagInPayload() {
        VoiceSystemIntegrator integrator = new VoiceSystemIntegrator();
        String emotional = new String(integrator.processVoiceRequest(
            new VoiceReplyRequest(null, null, "위험해", "ko-KR", true, VoiceEmotionTone.URGENT, EmotionState.ALERT)
        ).orElseThrow(), StandardCharsets.UTF_8);
        String calm = new String(integrator.processVoiceRequest(
            new VoiceReplyRequest(null, null, "안녕", "ko-KR", true, VoiceEmotionTone.CALM, EmotionState.CALM)
        ).orElseThrow(), StandardCharsets.UTF_8);

        assertTrue(emotional.contains("|true|"));
        assertTrue(calm.contains("|false|"));
    }

    @Test void includesPlayerContextTagInPayload() {
        VoiceSystemIntegrator integrator = new VoiceSystemIntegrator();
        String payload = new String(integrator.processVoiceRequest(
            new VoiceReplyRequest(
                null,
                null,
                "dialogue:greet:morning|dialogue:player_context:activity=mining|dialogue:player_context:gifted=diamond|dialogue:player_context:dislikes_known",
                "ko-KR",
                true
            )
        ).orElseThrow(), StandardCharsets.UTF_8);

        assertTrue(payload.contains("dialogue:player_context:activity=mining"));
        assertTrue(payload.contains("dialogue:player_context:gifted=diamond"));
        assertTrue(payload.contains("dialogue:player_context:dislikes_known"));
    }

    @Test void carriesVoiceGreetingPrefixInPayload() {
        VoiceSystemIntegrator integrator = new VoiceSystemIntegrator();
        String payload = new String(integrator.processVoiceRequest(
            new VoiceReplyRequest(null, null, "voice:greeting:evening|dialogue:greet:evening", "ko-KR", true)
        ).orElseThrow(), StandardCharsets.UTF_8);

        assertTrue(payload.contains("voice:greeting:evening"));
    }

    @Test void usesCombatVariantForCombatDialoguePayload() {
        VoiceSystemIntegrator integrator = new VoiceSystemIntegrator();
        String payload = new String(integrator.processVoiceRequest(
            new VoiceReplyRequest(null, null, "dialogue:combat:start:v1|dialogue:danger:v1", "ko-KR", true, VoiceEmotionTone.URGENT, EmotionState.ALERT)
        ).orElseThrow(), StandardCharsets.UTF_8);

        assertTrue(payload.contains("긴박한") || payload.contains("공격적"));
    }

    @Test void usesDiscoveryVariantForDiscoveryDialoguePayload() {
        VoiceSystemIntegrator integrator = new VoiceSystemIntegrator();
        String payload = new String(integrator.processVoiceRequest(
            new VoiceReplyRequest(null, null, "dialogue:discovery:v1|dialogue:explore:structure_found:v1", "ko-KR", true, VoiceEmotionTone.CALM, EmotionState.EXCITED)
        ).orElseThrow(), StandardCharsets.UTF_8);

        assertTrue(payload.contains("놀란") || payload.contains("감탄"));
    }

    @Test void usesPriorityAdjustedSpeedForCombatPayload() {
        VoiceSystemIntegrator integrator = new VoiceSystemIntegrator();
        String payload = new String(integrator.processVoiceRequest(
            new VoiceReplyRequest(null, null, "dialogue:combat:start:v1|dialogue:danger:v1", "ko-KR", true, VoiceEmotionTone.URGENT, EmotionState.ALERT)
        ).orElseThrow(), StandardCharsets.UTF_8);

        assertTrue(payload.contains("|1.5|"));
    }

    @Test void carriesCombatAndDiscoveryVoiceTriggerPrefixesInPayload() {
        VoiceSystemIntegrator integrator = new VoiceSystemIntegrator();
        String combat = new String(integrator.processVoiceRequest(
            new VoiceReplyRequest(null, null, "voice:combat:start|dialogue:combat:start:v1", "ko-KR", true, VoiceEmotionTone.URGENT, EmotionState.ALERT)
        ).orElseThrow(), StandardCharsets.UTF_8);
        String discovery = new String(integrator.processVoiceRequest(
            new VoiceReplyRequest(null, null, "voice:discovery:rare_item:item=loot|dialogue:discover:item_drop:count=3", "ko-KR", true, VoiceEmotionTone.CHEERFUL, EmotionState.EXCITED)
        ).orElseThrow(), StandardCharsets.UTF_8);

        assertTrue(combat.contains("voice:combat:start"));
        assertTrue(discovery.contains("voice:discovery:rare_item:item=loot"));
    }

    @Test void carriesVoiceGreetingAndSessionPrefixesInPayloadContext() {
        VoiceSystemIntegrator integrator = new VoiceSystemIntegrator();
        String payload = new String(integrator.processVoiceRequest(
            new VoiceReplyRequest(
                null,
                null,
                "voice:greeting:evening:1|voice:session:turns=2|voice:session:active=true|dialogue:greet:evening",
                "ko-KR",
                true
            )
        ).orElseThrow(), StandardCharsets.UTF_8);

        assertTrue(payload.contains("voice:greeting:evening:1"));
        assertTrue(payload.contains("voice:session:turns=2"));
        assertTrue(payload.contains("voice:session:active=true"));
    }

    @Test void includesQueuePriorityInGeneratedPayload() {
        VoiceSystemIntegrator integrator = new VoiceSystemIntegrator();
        String payload = new String(integrator.processVoiceRequest(
            new VoiceReplyRequest(null, null, "voice:combat:start|dialogue:combat:start:v1", "ko-KR", true, VoiceEmotionTone.URGENT, EmotionState.ALERT)
        ).orElseThrow(), StandardCharsets.UTF_8);

        assertTrue(payload.contains("|4|"));
    }
}
