package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class KoreanIntentHeuristicsPhase11CombatTest {
    private final KoreanTextNormalizer normalizer = new KoreanTextNormalizer();
    private final KoreanIntentHeuristics heuristics = new KoreanIntentHeuristics();

    private DialogueIntent infer(String text) {
        return this.heuristics.infer(this.normalizer.normalize(text), text).orElseThrow();
    }

    @Test
    void phase11CombatUtteranceVariantsResolveExpectedSubactions() {
        assertSubaction("싸움 끝내", "stop_combat");
        assertSubaction("전투 중단해", "stop_combat");
        assertSubaction("도망가", "stop_combat");
        assertSubaction("후퇴해", "stop_combat");
        assertSubaction("날 보호해줘", "protect_player");
        assertSubaction("방패막이 해줘", "protect_player");
        assertSubaction("옆에 붙어서 지켜줘", "protect_player");
        assertSubaction("활 쏘는 놈 먼저 처리해", "target_priority");
        assertSubaction("사격하는 놈부터 잡아", "target_priority");
        assertSubaction("뒤에 있는 거 먼저 잡아", "target_priority");
        assertSubaction("스켈레톤 먼저", "target_priority");
        assertSubaction("신중하게 싸워", "combat_style");
        assertSubaction("체력 아끼면서 싸워", "combat_style");
        assertSubaction("막 달려들지 마", "combat_style");
        assertSubaction("싸우면서 아이템도 주워", "loot_after_combat");
        assertSubaction("저 스켈레톤 잡아줘", "attack_target");
        assertSubaction("저 크리퍼 처리해줘", "attack_target");
        assertSubaction("저 드라운드 없애줘", "attack_target");
        assertSubaction("좀비 군단 해치워", "attack_target");
        assertSubaction("같이 싸워", "combat_style");
    }

    @Test
    void rangedPriorityVariantsSetRangedMode() {
        DialogueIntent intent = infer("활 쏘는 놈 먼저 처리해");

        assertEquals("target_priority", intent.subaction().orElseThrow());
        assertEquals("ranged", intent.slots().get("priority_mode").getAsString());
    }

    @Test
    void defensiveStyleVariantsLowerAggression() {
        DialogueIntent intent = infer("신중하게 싸워");

        assertEquals("combat_style", intent.subaction().orElseThrow());
        assertEquals("low", intent.slots().get("aggression").getAsString());
    }

    private void assertSubaction(String utterance, String expectedSubaction) {
        assertEquals(expectedSubaction, infer(utterance).subaction().orElseThrow(), utterance);
    }
}
