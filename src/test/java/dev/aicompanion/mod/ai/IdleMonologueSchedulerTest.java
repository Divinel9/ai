package dev.aicompanion.mod.ai;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class IdleMonologueSchedulerTest {
    @Test void suppressedInConversation() { assertTrue(IdleMonologueScheduler.isSuppressed(true, false)); }
    @Test void suppressedInCombat() { assertTrue(IdleMonologueScheduler.isSuppressed(false, true)); }
    @Test void hasEightCodes() { assertTrue(IdleMonologueScheduler.MONOLOGUE_CODES.length >= 8); }
    @Test void controllerSuppressesMonologueWhenBusy() { assertTrue(new IdleBehaviorController(new java.util.Random(0L)).tryScheduleMonologue(3000L, true, false).isEmpty()); }
}
