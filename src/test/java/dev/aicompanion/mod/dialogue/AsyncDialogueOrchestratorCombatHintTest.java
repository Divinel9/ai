package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import dev.aicompanion.mod.behavior.CompanionDirective;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

final class AsyncDialogueOrchestratorCombatHintTest {
    @Test
    void forcesShortResponseHintDuringCombatDirective() {
        DialogueIntent intent = DialogueIntent.freeform("도와줘", 0.9D, "heuristic-chat")
            .withOmniMetadata("conversation_social", "chat", new JsonObject(), false, null, List.of("CHAT"));

        assertTrue(AsyncDialogueOrchestrator.shouldForceShortCombatResponse(CompanionDirective.COMBAT_SUPPORT, intent));
    }

    @Test
    void forcesShortResponseHintForCombatActionableIntent() {
        DialogueIntent intent = new DialogueIntent(
            DialogueIntentType.COMBAT,
            "싸워",
            Optional.of(CompanionDirective.COMBAT_SUPPORT),
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            false,
            Optional.empty(),
            Optional.empty(),
            new JsonObject(),
            false,
            Optional.empty(),
            List.of("COMBAT_SUPPORT"),
            Optional.empty(),
            0.9D,
            "heuristic-combat",
            List.of(),
            List.of(),
            List.of()
        );

        assertTrue(AsyncDialogueOrchestrator.shouldForceShortCombatResponse(CompanionDirective.OBSERVE_WORLD, intent));
    }

    @Test
    void doesNotForceShortResponseHintOutsideCombat() {
        DialogueIntent intent = DialogueIntent.freeform("안녕", 0.8D, "heuristic-chat")
            .withOmniMetadata("conversation_social", "chat", new JsonObject(), false, null, List.of("CHAT"));

        assertFalse(AsyncDialogueOrchestrator.shouldForceShortCombatResponse(CompanionDirective.OBSERVE_WORLD, intent));
    }

    @Test
    void mergesShortResponseHintIntoSlots() {
        JsonObject slots = new JsonObject();
        slots.addProperty("entity_target", "zombie");
        DialogueIntent intent = new DialogueIntent(
            DialogueIntentType.COMBAT,
            "공격해",
            Optional.of(CompanionDirective.COMBAT_SUPPORT),
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            false,
            Optional.of("protection_combat"),
            Optional.of("attack_target"),
            slots,
            false,
            Optional.empty(),
            List.of("COMBAT_SUPPORT"),
            Optional.empty(),
            0.9D,
            "heuristic-combat",
            List.of(),
            List.of(),
            List.of()
        );

        DialogueIntent hinted = AsyncDialogueOrchestrator.applyCombatResponseLengthHint(null, intent);

        assertEquals("zombie", hinted.slots().get("entity_target").getAsString());
        assertEquals("short", hinted.slots().get("response_length").getAsString());
    }

    @Test
    void combatDirectiveAddsShortHintEvenForNonCombatReplyPayload() {
        DialogueIntent intent = new DialogueIntent(
            DialogueIntentType.FREEFORM_CONVERSATION,
            "보고해",
            Optional.of(CompanionDirective.COMBAT_SUPPORT),
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            false,
            Optional.of("conversation_social"),
            Optional.of("chat"),
            new JsonObject(),
            false,
            Optional.empty(),
            List.of("CHAT"),
            Optional.empty(),
            0.84D,
            "heuristic-chat",
            List.of(),
            List.of(),
            List.of()
        );

        DialogueIntent hinted = AsyncDialogueOrchestrator.applyCombatResponseLengthHint(null, intent);

        assertEquals("short", hinted.slots().get("response_length").getAsString());
    }

    @Test
    void executesHeuristicCombatPreviewWithoutLlm() {
        DialogueIntent intent = new DialogueIntent(
            DialogueIntentType.COMBAT,
            "크리퍼 먼저",
            Optional.of(CompanionDirective.COMBAT_SUPPORT),
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            Optional.empty(),
            false,
            Optional.of("protection_combat"),
            Optional.of("target_priority"),
            new JsonObject(),
            false,
            Optional.empty(),
            List.of("COMBAT_SUPPORT"),
            Optional.empty(),
            0.84D,
            "heuristic-combat-priority",
            List.of(),
            List.of(),
            List.of()
        );

        assertTrue(AsyncDialogueOrchestrator.shouldExecuteImmediatelyFromPreview(intent));
    }

    @Test
    void executesReadOnlyPreviewWithoutLlm() {
        DialogueIntent intent = DialogueIntent.freeform("인벤 보여줘", 0.84D, "heuristic-observe")
            .withOmniMetadata("observation_reporting", "inventory_report", new JsonObject(), false, null, List.of("OBSERVE_WORLD"));

        assertTrue(AsyncDialogueOrchestrator.shouldExecuteImmediatelyFromPreview(intent));
    }

    @Test
    void keepsConversationalPreviewOnLlmPath() {
        DialogueIntent intent = DialogueIntent.freeform("안녕", 0.84D, "heuristic-chat")
            .withOmniMetadata("conversation_social", "chat", new JsonObject(), false, null, List.of("CHAT"));

        assertFalse(AsyncDialogueOrchestrator.shouldExecuteImmediatelyFromPreview(intent));
    }
}
