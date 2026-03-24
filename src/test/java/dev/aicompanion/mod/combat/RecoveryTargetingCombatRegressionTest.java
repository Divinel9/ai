package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.ai.RecoveryTargeting;
import org.junit.jupiter.api.Test;

final class RecoveryTargetingCombatRegressionTest {
    @Test
    void recognizesExpandedCombatRetreatPhrases() {
        assertTrue(RecoveryTargeting.isRecoveryRequest("뒤로 와"));
        assertTrue(RecoveryTargeting.isRecoveryRequest("살아서 돌아와"));
        assertTrue(RecoveryTargeting.isRecoveryRequest("지금 전장 이탈"));
    }

    @Test
    void infersRetreatModeFromFallbackLanguage() {
        assertEquals("retreat", RecoveryTargeting.inferRequestedModeFromText("빨리 후퇴해"));
        assertEquals("retreat", RecoveryTargeting.inferRequestedModeFromText("위험하니 빠져"));
    }

    @Test
    void regroupLanguageCountsAsRecoveryAndMapsToRegroup() {
        assertTrue(RecoveryTargeting.isRecoveryRequest("내 쪽으로 붙어"));
        assertTrue(RecoveryTargeting.isRecoveryRequest("합류해"));
        assertEquals("regroup", RecoveryTargeting.inferRequestedModeFromText("내 쪽으로 붙어"));
        assertEquals("regroup", RecoveryTargeting.normalizeRequestedMode("stick to me"));
    }
}
