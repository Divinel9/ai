package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class CriticalDangerHandlerTest {
    @Test void healthTriggers() { assertTrue(new CriticalDangerHandler().isCriticalDanger(0.08f, false)); }
    @Test void fusingTriggers() { assertTrue(new CriticalDangerHandler().isCriticalDanger(0.5f, true)); }
    @Test void safeStateDoesNotTrigger() { assertFalse(new CriticalDangerHandler().isCriticalDanger(0.5f, false)); }
}
