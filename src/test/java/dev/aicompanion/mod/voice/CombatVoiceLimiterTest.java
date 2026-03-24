package dev.aicompanion.mod.voice;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class CombatVoiceLimiterTest {
    @Test void trimsLongCombatText() { assertTrue(CombatVoiceLimiter.limitForCombat("123456789012345678901234567890").length() <= 20); }
    @Test void keepsShortCombatText() { assertTrue(CombatVoiceLimiter.limitForCombat("짧은 문장").equals("짧은 문장")); }
    @Test void combatContextCheck() { assertTrue(CombatVoiceLimiter.isInCombatContext(TtsPriorityContext.COMBAT)); assertFalse(CombatVoiceLimiter.isInCombatContext(TtsPriorityContext.NORMAL)); }
}
