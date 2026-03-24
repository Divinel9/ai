package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import java.util.List;
import dev.aicompanion.mod.voice.TtsPriorityContext;
import org.junit.jupiter.api.Test;

final class DialogueIntentExecutorVoicePolicyTest {
    @Test
    void skipsVoiceForReadOnlyDiagnosticsReplies() {
        DialogueIntent diagnosticsIntent = DialogueIntent.freeform("diagnostics", 0.9D, "test")
            .withOmniMetadata("system_voice_task_control", "diagnostics", new JsonObject(), false, null, List.of("REPORT_DIAGNOSTICS"));

        assertFalse(DialogueIntentExecutor.shouldQueueVoiceReply(diagnosticsIntent, "Current diagnostics: interpreter=openai, voice_total_ms=2400."));
        assertFalse(DialogueIntentExecutor.shouldPreferLowLatencyVoice(diagnosticsIntent, "Current diagnostics: interpreter=openai, voice_total_ms=2400."));
    }

    @Test
    void skipsVoiceForObservationReports() {
        DialogueIntent statusIntent = DialogueIntent.freeform("status", 0.9D, "test")
            .withOmniMetadata("observation_reporting", "status_report", new JsonObject(), false, null, List.of("REPORT_STATUS"));

        assertFalse(DialogueIntentExecutor.shouldQueueVoiceReply(statusIntent, "I am moving carefully near the player right now."));
        assertFalse(DialogueIntentExecutor.shouldPreferLowLatencyVoice(statusIntent, "I am moving carefully near the player right now."));
    }

    @Test
    void keepsLowLatencyVoiceForActionableFreeformReplies() {
        DialogueIntent combatIntent = DialogueIntent.freeform("combat", 0.9D, "test")
            .withOmniMetadata("protection_combat", "attack_target", new JsonObject(), false, null, List.of("COMBAT_SUPPORT"));

        assertTrue(DialogueIntentExecutor.shouldQueueVoiceReply(combatIntent, "I see it. I will handle it now."));
        assertTrue(DialogueIntentExecutor.shouldPreferLowLatencyVoice(combatIntent, "I see it. I will handle it now."));
        assertEquals(TtsPriorityContext.COMBAT, DialogueIntentExecutor.voicePriorityContext(combatIntent, "I see it. I will handle it now."));
    }

    @Test
    void keepsVoiceButDropsLowLatencyPreferenceForConversationOnlyReplies() {
        DialogueIntent freeformIntent = DialogueIntent.freeform("chat", 0.9D, "test")
            .withOmniMetadata("conversation_social", "chat", new JsonObject(), false, null, List.of("CHAT"))
            .withGeneratedReply("The cave feels quiet today. I will stay close.");

        assertTrue(DialogueIntentExecutor.shouldQueueVoiceReply(freeformIntent, "The cave feels quiet today. I will stay close."));
        assertFalse(DialogueIntentExecutor.shouldPreferLowLatencyVoice(freeformIntent, "The cave feels quiet today. I will stay close."));
        assertEquals(TtsPriorityContext.CASUAL, DialogueIntentExecutor.voicePriorityContext(freeformIntent, "The cave feels quiet today. I will stay close."));
    }

    @Test
    void mapsRecoveryRepliesToAlertPriority() {
        DialogueIntent recoveryIntent = DialogueIntent.freeform("불 피해", 0.9D, "test")
            .withOmniMetadata("fluids_fire_hazards", "recover_to_safety", new JsonObject(), false, null, List.of("RECOVER_TO_SAFETY"));

        assertEquals(TtsPriorityContext.ALERT, DialogueIntentExecutor.voicePriorityContext(recoveryIntent, "I will move to safety now."));
    }
}
