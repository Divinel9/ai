package dev.aicompanion.mod.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class KoreanIntentHeuristicsPhase9CombatTest {
    private final KoreanTextNormalizer normalizer = new KoreanTextNormalizer();
    private final KoreanIntentHeuristics heuristics = new KoreanIntentHeuristics();

    private DialogueIntent infer(String text) {
        return this.heuristics.infer(this.normalizer.normalize(text), text).orElseThrow();
    }

    @Test
    void stopCombat_싸움그만해_overridesCancelTask() {
        DialogueIntent intent = infer("싸움 그만해");
        assertEquals("protection_combat", intent.intentFamily().orElseThrow());
        assertEquals("stop_combat", intent.subaction().orElseThrow());
    }

    @Test
    void protectPlayer_지켜줘_overridesGuardArea() {
        DialogueIntent intent = infer("지켜줘");
        assertEquals("protection_combat", intent.intentFamily().orElseThrow());
        assertEquals("protect_player", intent.subaction().orElseThrow());
    }

    @Test
    void protectPlayer_지켜줘WithSpace_overridesGuardArea() {
        DialogueIntent intent = infer("지켜 줘");
        assertEquals("protection_combat", intent.intentFamily().orElseThrow());
        assertEquals("protect_player", intent.subaction().orElseThrow());
    }

    @Test
    void guardArea_plain지켜_staysGuardArea() {
        DialogueIntent intent = infer("여기 지켜");
        assertEquals("follow_positioning", intent.intentFamily().orElseThrow());
        assertEquals("guard_area", intent.subaction().orElseThrow());
    }

    @Test
    void combatPriority_크리퍼먼저_setsPriorityTarget() {
        DialogueIntent intent = infer("크리퍼 먼저");
        assertEquals("target_priority", intent.subaction().orElseThrow());
        assertEquals("creeper", intent.slots().get("priority_target").getAsString());
    }

    @Test
    void combatPriority_원거리부터_setsRangedMode() {
        DialogueIntent intent = infer("원거리부터");
        assertEquals("target_priority", intent.subaction().orElseThrow());
        assertEquals("ranged", intent.slots().get("priority_mode").getAsString());
    }

    @Test
    void combatStyle_더공격적으로_setsHighAggression() {
        DialogueIntent intent = infer("더 공격적으로");
        assertEquals("combat_style", intent.subaction().orElseThrow());
        assertEquals("high", intent.slots().get("aggression").getAsString());
    }

    @Test
    void combatStyle_무리하지마_setsLowAggressionRetreatThreshold() {
        DialogueIntent intent = infer("무리하지 마");
        assertEquals("combat_style", intent.subaction().orElseThrow());
        assertEquals("low", intent.slots().get("aggression").getAsString());
        assertEquals(0.4D, intent.slots().get("retreat_threshold").getAsDouble());
    }

    @Test
    void lootAfterCombat_전투후아이템챙겨_resolvesLootSubaction() {
        DialogueIntent intent = infer("전투 후 아이템 챙겨");
        assertEquals("loot_after_combat", intent.subaction().orElseThrow());
        assertTrue(intent.canonicalActions().contains("GATHER_RESOURCE"));
    }

    @Test
    void stopCombat_공격멈춰_staysStopCombat() {
        DialogueIntent intent = infer("공격 멈춰");
        assertEquals("stop_combat", intent.subaction().orElseThrow());
    }

    @Test
    void protectPlayer_내주변적막아줘_staysProtectPlayer() {
        DialogueIntent intent = infer("내 주변 적 막아줘");
        assertEquals("protect_player", intent.subaction().orElseThrow());
    }
}
