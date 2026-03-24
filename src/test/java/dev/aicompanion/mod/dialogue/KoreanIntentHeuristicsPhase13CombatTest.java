package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class KoreanIntentHeuristicsPhase13CombatTest {
    private final KoreanTextNormalizer normalizer = new KoreanTextNormalizer();
    private final KoreanIntentHeuristics heuristics = new KoreanIntentHeuristics();

    private String subaction(String text) {
        return this.heuristics.infer(this.normalizer.normalize(text), text).orElseThrow().subaction().orElseThrow();
    }

    @Test
    void additionalStopCombatVariants() {
        assertEquals("stop_combat", subaction("싸움 멈춰"));
        assertEquals("stop_combat", subaction("공격 중단"));
        assertEquals("stop_combat", subaction("전투 포기"));
        assertEquals("stop_combat", subaction("잠깐 멈춰봐"));
        assertEquals("stop_combat", subaction("공격 그만"));
        assertEquals("stop_combat", subaction("물러서"));
    }

    @Test
    void additionalCombatStyleVariants() {
        assertEquals("combat_style", subaction("빠르게 처리해"));
        assertEquals("combat_style", subaction("같이 싸워줘"));
        assertEquals("combat_style", subaction("조심해서 싸워"));
        assertEquals("combat_style", subaction("천천히 싸워"));
        assertEquals("combat_style", subaction("방어적으로"));
        assertEquals("combat_style", subaction("방패 들고 싸워"));
    }

    @Test
    void additionalProtectVariants() {
        assertEquals("protect_player", subaction("내 앞에서 막아줘"));
        assertEquals("protect_player", subaction("나 대신 맞아줘"));
        assertEquals("protect_player", subaction("날 막아줘"));
    }

    @Test
    void additionalAttackTargetVariants() {
        assertEquals("attack_target", subaction("스켈레톤 뒤로 돌아가서 때려"));
        assertEquals("attack_target", subaction("엔더맨 눈 마주치지 마"));
        assertEquals("attack_target", subaction("거미 독 조심해서 싸워"));
    }
}
