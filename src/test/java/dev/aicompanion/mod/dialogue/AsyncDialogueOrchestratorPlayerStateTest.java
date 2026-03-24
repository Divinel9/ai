package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import java.util.UUID;
import org.junit.jupiter.api.Test;

final class AsyncDialogueOrchestratorPlayerStateTest {
    @Test
    void storesResolvedReferenceByPlayerHistory() {
        AsyncDialogueOrchestrator orchestrator = new AsyncDialogueOrchestrator();
        UUID playerUuid = UUID.randomUUID();
        orchestrator.conversationHistoryForTest().addTurn(
            playerUuid,
            new PlayerConversationHistory.ConversationTurn("diamond 캐줘", "", 10L)
        );

        assertTrue(ConversationContextResolver.resolveReference(
            "아까 말한 거 해줘",
            orchestrator.conversationHistoryForTest().getHistory(playerUuid)
        ).isPresent());
    }

    @Test
    void tracksPlayerNameRegistrySeparately() {
        AsyncDialogueOrchestrator orchestrator = new AsyncDialogueOrchestrator();
        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();
        orchestrator.playerNameRegistryForTest().register(first, "Steve");
        orchestrator.playerNameRegistryForTest().register(second, "Alex");

        assertEquals("Steve", orchestrator.playerNameRegistryForTest().getName(first).orElseThrow());
        assertEquals("Alex", orchestrator.playerNameRegistryForTest().getName(second).orElseThrow());
    }

    @Test
    void tracksActivityAndPreferenceSeparately() {
        AsyncDialogueOrchestrator orchestrator = new AsyncDialogueOrchestrator();
        UUID playerUuid = UUID.randomUUID();
        orchestrator.playerPreferenceTrackerForTest().recordRequest(playerUuid, "iron_ore");
        orchestrator.playerActivityTrackerForTest().recordActivity(playerUuid, "mining");

        assertEquals(1, orchestrator.playerPreferenceTrackerForTest().getRequestCount(playerUuid, "iron_ore"));
        assertEquals("mining", orchestrator.playerActivityTrackerForTest().getDominantActivity(playerUuid).orElseThrow());
    }

    @Test
    void usesPerPlayerRelationshipTrustInDialogueContext() {
        AsyncDialogueOrchestrator orchestrator = new AsyncDialogueOrchestrator();
        UUID playerUuid = UUID.randomUUID();
        orchestrator.multiPlayerRelationshipManagerForTest().getOrCreate(playerUuid).onPlayerPraise();
        DialogueIntent greeting = DialogueIntent.freeform("안녕", 0.8D, "heuristic")
            .withOmniMetadata("conversation_social", "chat", new JsonObject(), false, null, java.util.List.of("CHAT"));

        DialogueSystemIntegrator.DialogueContext context = orchestrator.buildDialogueQualityContextForTest(null, playerUuid, greeting, 77L);

        assertTrue(context.trustLevel() > 0.1F);
    }

    @Test
    void dialogueContextIncludesPlayerSpecificStatuses() {
        AsyncDialogueOrchestrator orchestrator = new AsyncDialogueOrchestrator();
        UUID playerUuid = UUID.randomUUID();
        orchestrator.playerNameRegistryForTest().register(playerUuid, "철수");
        orchestrator.playerPreferenceTrackerForTest().recordRequest(playerUuid, "iron_ore");
        orchestrator.playerActivityTrackerForTest().recordActivity(playerUuid, "mining");
        orchestrator.giftMemoryForTest().recordGift(playerUuid, "diamond", 1, 20L);
        orchestrator.playerDislikeTrackerForTest().recordDislike(playerUuid, "attack_target");
        for (int i = 0; i < 30; i++) {
            orchestrator.multiPlayerRelationshipManagerForTest().getOrCreate(playerUuid).onCommandAccepted();
        }
        DialogueIntent greeting = DialogueIntent.freeform("안녕", 0.8D, "heuristic")
            .withOmniMetadata("conversation_social", "chat", new JsonObject(), false, null, java.util.List.of("CHAT"));

        DialogueSystemIntegrator.DialogueContext context = orchestrator.buildDialogueQualityContextForTest(null, playerUuid, greeting, 77L);

        assertTrue(context.playerContextStatus().contains("dialogue:player_context:activity=mining"));
        assertTrue(context.playerContextStatus().contains("dialogue:player_context:preference=iron_ore"));
        assertTrue(context.playerContextStatus().contains("dialogue:player_context:nickname=철수아"));
        assertTrue(context.playerContextStatus().contains("dialogue:player_context:gifted=diamond"));
        assertTrue(context.playerContextStatus().contains("dialogue:player_context:dislikes_known"));
    }

    @Test
    void rewriteAddsMentionedPlayerNames() {
        AsyncDialogueOrchestrator orchestrator = new AsyncDialogueOrchestrator();
        UUID playerUuid = UUID.randomUUID();
        UUID mentioned = UUID.randomUUID();
        orchestrator.playerNameRegistryForTest().register(playerUuid, "Steve");
        orchestrator.playerNameRegistryForTest().register(mentioned, "Alex");

        String rewritten = orchestrator.rewriteMessageWithContextForTest(playerUuid, "Alex한테 말해줘");

        assertTrue(rewritten.contains("mentions=Alex"));
    }

    @Test
    void rewriteAddsPlayerContextHintsFromActivityPreferenceAndNickname() {
        AsyncDialogueOrchestrator orchestrator = new AsyncDialogueOrchestrator();
        UUID playerUuid = UUID.randomUUID();
        orchestrator.playerNameRegistryForTest().register(playerUuid, "철수");
        orchestrator.playerPreferenceTrackerForTest().recordRequest(playerUuid, "iron_ore");
        orchestrator.playerActivityTrackerForTest().recordActivity(playerUuid, "mining");
        for (int i = 0; i < 30; i++) {
            orchestrator.multiPlayerRelationshipManagerForTest().getOrCreate(playerUuid).onCommandAccepted();
        }

        String rewritten = orchestrator.rewriteMessageWithContextForTest(playerUuid, "도와줘");

        assertTrue(rewritten.contains("player_context="));
        assertTrue(rewritten.contains("activity=mining"));
        assertTrue(rewritten.contains("preference=iron_ore"));
        assertTrue(rewritten.contains("nickname=철수아"));
    }

    @Test
    void rewriteIncludesDislikeHintWhenDislikeMemoryExists() {
        AsyncDialogueOrchestrator orchestrator = new AsyncDialogueOrchestrator();
        UUID playerUuid = UUID.randomUUID();
        orchestrator.playerDislikeTrackerForTest().recordDislike(playerUuid, "attack_target");

        String rewritten = orchestrator.rewriteMessageWithContextForTest(playerUuid, "도와줘");

        assertTrue(rewritten.contains("dislikes_known=true"));
    }

    @Test
    void rewriteIncludesGiftHintWhenGiftMemoryExists() {
        AsyncDialogueOrchestrator orchestrator = new AsyncDialogueOrchestrator();
        UUID playerUuid = UUID.randomUUID();
        orchestrator.giftMemoryForTest().recordGift(playerUuid, "diamond", 1, 20L);

        String rewritten = orchestrator.rewriteMessageWithContextForTest(playerUuid, "도와줘");

        assertTrue(rewritten.contains("gifted=diamond"));
    }
}
