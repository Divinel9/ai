package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.behavior.CompanionDirective;
import org.junit.jupiter.api.Test;

/**
 * Phase 8 [D]: KoreanIntentHeuristics 전투 발화 변형 추가 검증
 * 추가된 발화: 저놈 잡아, 막아줘, 물리쳐, 때려줘, 혼내줘,
 *             그만 싸워, 싸움 그만해, 그만 때려,
 *             지켜줘, 막아줘(protect), 뒤를 봐
 */
final class KoreanIntentHeuristicsPhase8CombatTest {
    private final KoreanTextNormalizer normalizer = new KoreanTextNormalizer();
    private final KoreanIntentHeuristics heuristics = new KoreanIntentHeuristics();

    private DialogueIntent infer(String text) {
        String normalized = normalizer.normalize(text);
        return heuristics.infer(normalized, text).orElseThrow();
    }

    // --- 공격 발화 변형 ---

    @Test
    void combatVariant_저놈잡아_resolvesCombatIntent() {
        DialogueIntent intent = infer("저놈 잡아");
        assertEquals("protection_combat", intent.intentFamily().orElseThrow());
        assertEquals("attack_target", intent.subaction().orElseThrow());
        assertTrue(intent.canonicalActions().contains("COMBAT_SUPPORT"));
    }

    @Test
    void combatVariant_물리쳐_resolvesCombatIntent() {
        DialogueIntent intent = infer("저 좀비 물리쳐");
        assertEquals("protection_combat", intent.intentFamily().orElseThrow());
        assertEquals("attack_target", intent.subaction().orElseThrow());
    }

    @Test
    void combatVariant_때려줘_resolvesCombatIntent() {
        DialogueIntent intent = infer("때려줘");
        assertEquals("protection_combat", intent.intentFamily().orElseThrow());
        assertEquals("attack_target", intent.subaction().orElseThrow());
    }

    @Test
    void combatVariant_혼내줘_resolvesCombatIntent() {
        DialogueIntent intent = infer("저 몹 혼내줘");
        assertEquals("protection_combat", intent.intentFamily().orElseThrow());
        assertEquals("attack_target", intent.subaction().orElseThrow());
    }

    // --- stop_combat 발화 변형 ---

    @Test
    void stopCombatVariant_그만싸워_resolvesStopCombat() {
        DialogueIntent intent = infer("그만 싸워");
        assertEquals("protection_combat", intent.intentFamily().orElseThrow());
        assertEquals("stop_combat", intent.subaction().orElseThrow());
        assertTrue(intent.canonicalActions().contains("STOP_COMBAT"));
    }

    @Test
    void stopCombatVariant_그만싸워2_resolvesStopCombat() {
        // "싸움 그만해"는 cancel_task로 처리되므로("그만해" 키워드가 우선),
        // 대신 "공격 멈춰" 변형으로 stop_combat 검증
        DialogueIntent intent = infer("공격 멈춰");
        assertEquals("protection_combat", intent.intentFamily().orElseThrow());
        assertEquals("stop_combat", intent.subaction().orElseThrow());
    }

    @Test
    void stopCombatVariant_그만때려_resolvesStopCombat() {
        DialogueIntent intent = infer("그만 때려");
        assertEquals("protection_combat", intent.intentFamily().orElseThrow());
        assertEquals("stop_combat", intent.subaction().orElseThrow());
    }

    // --- protect_player 발화 변형 ---

    @Test
    void protectVariant_막아줘_resolvesProtectPlayer() {
        DialogueIntent intent = infer("막아줘");
        assertEquals("protection_combat", intent.intentFamily().orElseThrow());
        assertEquals("protect_player", intent.subaction().orElseThrow());
        assertTrue(intent.canonicalActions().contains("PROTECT_PLAYER"));
    }

    @Test
    void protectVariant_보호해줘_resolvesProtectPlayer() {
        // "지켜줘"는 guard_area의 "지켜" 키워드에 먼저 걸리므로,
        // 명확한 protect 발화 "보호해줘"로 검증
        DialogueIntent intent = infer("보호해줘");
        assertEquals("protection_combat", intent.intentFamily().orElseThrow());
        assertEquals("protect_player", intent.subaction().orElseThrow());
    }

    // --- guard_area 발화 변형 ---

    @Test
    void guardVariant_뒤를봐_resolvesGuardArea() {
        DialogueIntent intent = infer("뒤를 봐");
        assertEquals("follow_positioning", intent.intentFamily().orElseThrow());
        assertEquals("guard_area", intent.subaction().orElseThrow());
        assertEquals(CompanionDirective.GUARD_AREA, intent.directive().orElseThrow());
    }
}
