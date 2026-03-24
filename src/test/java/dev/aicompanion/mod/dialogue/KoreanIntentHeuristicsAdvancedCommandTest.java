package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

final class KoreanIntentHeuristicsAdvancedCommandTest {
    private final KoreanTextNormalizer normalizer = new KoreanTextNormalizer();
    private final KoreanIntentHeuristics heuristics = new KoreanIntentHeuristics();

    @Test
    void routesNegatedCombatUtteranceToStopCombat() {
        DialogueIntent intent = infer("공격하지 마");

        assertEquals("protection_combat", intent.intentFamily().orElseThrow());
        assertEquals("stop_combat", intent.subaction().orElseThrow());
    }

    @Test
    void routesGenericNegatedTaskToCancelTask() {
        DialogueIntent intent = infer("절대 캐지 마");

        assertEquals("system_voice_task_control", intent.intentFamily().orElseThrow());
        assertEquals("cancel_task", intent.subaction().orElseThrow());
    }

    @Test
    void parsesSequentialCommandsThroughHeuristicEntryPoint() {
        List<DialogueIntent> intents = this.heuristics.inferSequence(
            this.normalizer.normalize("나무 베고 나서 크리퍼 막아줘"),
            "나무 베고 나서 크리퍼 막아줘"
        );

        assertEquals(2, intents.size());
        assertEquals("chop_tree", intents.get(0).subaction().orElseThrow());
        assertEquals("protect_player", intents.get(1).subaction().orElseThrow());
    }

    private DialogueIntent infer(String message) {
        return this.heuristics.infer(this.normalizer.normalize(message), message).orElseThrow();
    }
}
