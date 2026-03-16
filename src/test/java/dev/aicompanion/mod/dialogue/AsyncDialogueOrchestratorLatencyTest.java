package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.Test;

final class AsyncDialogueOrchestratorLatencyTest {
    @Test
    void immediateAcknowledgementPrefersActionableIntentTypes() {
        DialogueIntent combatIntent = DialogueIntent.freeform("combat", 0.90D, "test")
            .withOmniMetadata("protection_combat", "attack_target", new JsonObject(), false, null, List.of("COMBAT_SUPPORT"));
        DialogueIntent reportIntent = DialogueIntent.freeform("status", 0.90D, "test")
            .withOmniMetadata("observation_reporting", "status_report", new JsonObject(), false, null, List.of("REPORT_STATUS"));

        assertTrue(AsyncDialogueOrchestrator.shouldSendImmediateAcknowledgement(combatIntent));
        assertFalse(AsyncDialogueOrchestrator.shouldSendImmediateAcknowledgement(reportIntent));
        assertEquals("\uc54c\uaca0\uc5b4. \ubc14\ub85c \ucc98\ub9ac\ud560\uac8c.", AsyncDialogueOrchestrator.immediateAcknowledgement(combatIntent));
    }

    @Test
    void immediateAcknowledgementCoversTaskControlMutations() {
        DialogueIntent intent = DialogueIntent.freeform("pause", 0.80D, "test")
            .withOmniMetadata("system_voice_task_control", "pause_resume", new JsonObject(), false, null, List.of("PAUSE_TASK"));

        assertTrue(AsyncDialogueOrchestrator.shouldSendImmediateAcknowledgement(intent));
        assertEquals("\uc54c\uaca0\uc5b4. \ubc14\ub85c \ubc18\uc601\ud560\uac8c.", AsyncDialogueOrchestrator.immediateAcknowledgement(intent));
    }

    @Test
    void immediateAcknowledgementCoversUrgentRecovery() {
        JsonObject slots = new JsonObject();
        slots.addProperty("recovery_mode", "retreat");
        DialogueIntent intent = DialogueIntent.freeform("run away", 0.86D, "test")
            .withOmniMetadata("fluids_fire_hazards", "recover_to_safety", slots, false, null, List.of("RECOVER_TO_SAFETY"));

        assertTrue(AsyncDialogueOrchestrator.shouldSendImmediateAcknowledgement(intent));
        assertEquals("\uc54c\uaca0\uc5b4. \ubc14\ub85c \uc548\uc804\ud55c \ucabd\uc73c\ub85c \ube60\uc9c8\uac8c.", AsyncDialogueOrchestrator.immediateAcknowledgement(intent));
    }

    @Test
    void ignoresFreeformConversationForImmediateAck() {
        DialogueIntent intent = DialogueIntent.freeform("chat", 0.95D, "test")
            .withOmniMetadata("conversation_social", "chat", new JsonObject(), false, null, List.of("CHAT"));

        assertFalse(AsyncDialogueOrchestrator.shouldSendImmediateAcknowledgement(intent));
        assertEquals("", AsyncDialogueOrchestrator.immediateAcknowledgement(intent));
    }

    @Test
    void prefersSpecificCombatPreviewOverGenericFollowModelResult() {
        JsonObject previewSlots = new JsonObject();
        previewSlots.addProperty("entity_target", "slime");
        previewSlots.addProperty("entity_filter", "slime");
        DialogueIntent previewIntent = DialogueIntent.freeform("slime help", 0.84D, "heuristic-combat")
            .withPlan(List.of(new DialoguePlanStep(1, "COMBAT_SUPPORT", previewSlots, "Combat executor engages the requested nearby hostile target.")))
            .withOmniMetadata("protection_combat", "attack_target", previewSlots, false, null, List.of("COMBAT_SUPPORT"));
        DialogueIntent openAiIntent = DialogueIntent.freeform("slime help", 0.90D, "openai-follow")
            .withGeneratedReply("I'll stay with you.")
            .withPlan(List.of(new DialoguePlanStep(1, "FOLLOW_PLAYER", new JsonObject(), "Companion follows the player.")))
            .withOmniMetadata("follow_positioning", "follow_player", new JsonObject(), false, null, List.of("FOLLOW_PLAYER"));

        assertTrue(AsyncDialogueOrchestrator.shouldPreferPreviewIntent(previewIntent, openAiIntent));
    }

    @Test
    void doesNotPreferPreviewWhenModelKeepsSameCombatAction() {
        JsonObject previewSlots = new JsonObject();
        previewSlots.addProperty("entity_target", "slime");
        previewSlots.addProperty("entity_filter", "slime");
        DialogueIntent previewIntent = DialogueIntent.freeform("slime help", 0.84D, "heuristic-combat")
            .withPlan(List.of(new DialoguePlanStep(1, "COMBAT_SUPPORT", previewSlots, "Combat executor engages the requested nearby hostile target.")))
            .withOmniMetadata("protection_combat", "attack_target", previewSlots, false, null, List.of("COMBAT_SUPPORT"));
        DialogueIntent openAiIntent = DialogueIntent.freeform("slime help", 0.91D, "openai-combat")
            .withGeneratedReply("I'll handle it.")
            .withPlan(List.of(new DialoguePlanStep(1, "COMBAT_SUPPORT", previewSlots, "Combat executor engages the requested nearby hostile target.")))
            .withOmniMetadata("protection_combat", "attack_target", previewSlots, false, null, List.of("COMBAT_SUPPORT"));

        assertFalse(AsyncDialogueOrchestrator.shouldPreferPreviewIntent(previewIntent, openAiIntent));
    }

    @Test
    void chatSourceSuppressesImmediateAckEvenForActionableIntent() {
        DialogueIntent combatIntent = DialogueIntent.freeform("combat", 0.90D, "test")
            .withOmniMetadata("protection_combat", "attack_target", new JsonObject(), false, null, List.of("COMBAT_SUPPORT"));

        assertFalse(AsyncDialogueOrchestrator.shouldSendImmediateAcknowledgement(combatIntent, "chat"));
        assertTrue(AsyncDialogueOrchestrator.shouldSendImmediateAcknowledgement(combatIntent, "voice"));
        assertFalse(AsyncDialogueOrchestrator.shouldAllowImmediateAcknowledgementForSource("chat"));
        assertTrue(AsyncDialogueOrchestrator.shouldAllowImmediateAcknowledgementForSource("voice"));
    }

    @Test
    void voiceOnlyModeCanStillReceiveImmediateAck() {
        assertTrue(AsyncDialogueOrchestrator.shouldSendVoiceImmediateAcknowledgement(true, false, "\uc54c\uaca0\uc5b4. \ubc14\ub85c \uac08\uac8c."));
        assertFalse(AsyncDialogueOrchestrator.shouldSendSubtitleImmediateAcknowledgement(false, "\uc54c\uaca0\uc5b4. \ubc14\ub85c \uac08\uac8c."));
    }

    @Test
    void subtitleModeKeepsImmediateAckAsText() {
        assertTrue(AsyncDialogueOrchestrator.shouldSendSubtitleImmediateAcknowledgement(true, "\uc54c\uaca0\uc5b4. \ubc14\ub85c \uac08\uac8c."));
        assertFalse(AsyncDialogueOrchestrator.shouldSendVoiceImmediateAcknowledgement(true, true, "\uc54c\uaca0\uc5b4. \ubc14\ub85c \uac08\uac8c."));
    }

    @Test
    void voiceOnlyModeCanStillReceiveInFlightAck() {
        assertTrue(AsyncDialogueOrchestrator.shouldSendVoiceImmediateAcknowledgement(true, false, "\uc544\uc9c1 \ucc98\ub9ac \uc911\uc774\uc57c. \uc870\uae08\ub9cc \uae30\ub2e4\ub824\uc918."));
        assertFalse(AsyncDialogueOrchestrator.shouldSendSubtitleImmediateAcknowledgement(false, "\uc544\uc9c1 \ucc98\ub9ac \uc911\uc774\uc57c. \uc870\uae08\ub9cc \uae30\ub2e4\ub824\uc918."));
    }

    @Test
    void rejectsOnlyActiveInFlightRequests() {
        assertFalse(AsyncDialogueOrchestrator.shouldRejectWhileInFlight(null));
        assertTrue(AsyncDialogueOrchestrator.shouldRejectWhileInFlight(new CompletableFuture<>()));

        CompletableFuture<Void> completed = CompletableFuture.completedFuture(null);
        assertFalse(AsyncDialogueOrchestrator.shouldRejectWhileInFlight(completed));
    }

    @Test
    void urgentRecoveryIntentCanBypassInFlightRejection() {
        JsonObject slots = new JsonObject();
        slots.addProperty("recovery_mode", "hide");
        DialogueIntent intent = DialogueIntent.freeform("hide", 0.88D, "test")
            .withPlan(List.of(new DialoguePlanStep(1, "RECOVER_TO_SAFETY", slots, "Move to cover.")))
            .withOmniMetadata("fluids_fire_hazards", "recover_to_safety", slots, false, null, List.of("RECOVER_TO_SAFETY"));

        assertTrue(AsyncDialogueOrchestrator.shouldBypassInFlightRejection(Optional.of(intent)));
        assertTrue(AsyncDialogueOrchestrator.isUrgentRecoveryIntent(intent));
    }

    @Test
    void nonUrgentIntentDoesNotBypassInFlightRejection() {
        DialogueIntent intent = DialogueIntent.freeform("follow", 0.88D, "test")
            .withOmniMetadata("follow_positioning", "follow_player", new JsonObject(), false, null, List.of("FOLLOW_PLAYER"));

        assertFalse(AsyncDialogueOrchestrator.shouldBypassInFlightRejection(Optional.of(intent)));
        assertFalse(AsyncDialogueOrchestrator.isUrgentRecoveryIntent(intent));
    }

    @Test
    void newerAcceptedEpochSupersedesOlderAsyncResult() {
        assertTrue(AsyncDialogueOrchestrator.isSupersededAcceptedEpoch(3L, 4L));
        assertFalse(AsyncDialogueOrchestrator.isSupersededAcceptedEpoch(4L, 4L));
    }
}
