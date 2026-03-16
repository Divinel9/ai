package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class NaturalLanguageInterpreterTest {
    private final NaturalLanguageInterpreter interpreter = new NaturalLanguageInterpreter(
        new NoOpDialogueModelClient(),
        new KoreanTextNormalizer(),
        new KoreanIntentHeuristics(),
        new RuleBasedDialogueInterpreter()
    );

    @Test
    void keepsLongActionableCombatRequestsOnHeuristicActionPath() {
        DialogueIntent intent = this.interpreter.interpret(new DialogueContext(null, null, "동료야 슬라임 공격부터 먼저 해줘"));

        assertEquals(DialogueIntentType.COMBAT, intent.type());
        assertEquals("protection_combat", intent.intentFamily().orElseThrow());
        assertTrue(intent.canonicalActions().contains("COMBAT_SUPPORT"));
    }

    @Test
    void keepsLongTaskControlRequestsOnHeuristicActionPath() {
        DialogueIntent intent = this.interpreter.interpret(new DialogueContext(null, null, "동료야 지금 하던 작업은 잠깐 멈춰줘"));

        assertEquals("system_voice_task_control", intent.intentFamily().orElseThrow());
        assertTrue(intent.canonicalActions().contains("PAUSE_TASK"));
    }

    @Test
    void keepsLongKeepDistanceRequestsOnHeuristicFollowPath() {
        DialogueIntent intent = this.interpreter.interpret(new DialogueContext(null, null, "동료야 조금만 떨어져서 내 옆을 따라와"));

        assertEquals(DialogueIntentType.FOLLOW, intent.type());
        assertEquals("follow_positioning", intent.intentFamily().orElseThrow());
        assertEquals("keep_distance", intent.subaction().orElseThrow());
        assertTrue(intent.canonicalActions().contains("FOLLOW_PLAYER"));
    }

    @Test
    void keepsLongSmallTalkOnHeuristicConversationPath() {
        DialogueIntent intent = this.interpreter.interpret(new DialogueContext(null, null, "오늘은 같이 천천히 걸어가면 좋겠어"));

        assertEquals(DialogueIntentType.FREEFORM_CONVERSATION, intent.type());
        assertEquals("heuristic-chat", intent.rationale());
        assertEquals("conversation_social", intent.intentFamily().orElseThrow());
    }
}