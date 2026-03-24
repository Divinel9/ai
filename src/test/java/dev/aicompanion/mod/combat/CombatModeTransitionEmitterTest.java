package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class CombatModeTransitionEmitterTest {
    @Test void emitsOnChange() { assertEquals("combat:mode_change:AGGRESSIVE", new CombatModeTransitionEmitter().emitModeChange(CombatMode.DEFENSIVE, CombatMode.AGGRESSIVE).orElseThrow()); }
    @Test void emptyWhenUnchanged() { assertTrue(new CombatModeTransitionEmitter().emitModeChange(CombatMode.BALANCED, CombatMode.BALANCED).isEmpty()); }
    @Test void emitsFromNull() { assertEquals("combat:mode_change:DEFENSIVE", new CombatModeTransitionEmitter().emitModeChange(null, CombatMode.DEFENSIVE).orElseThrow()); }
}
