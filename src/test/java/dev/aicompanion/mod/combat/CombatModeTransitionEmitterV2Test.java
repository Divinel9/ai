package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class CombatModeTransitionEmitterV2Test {
    @Test
    void testWeaponDrawEmission() {
        assertEquals("combat.draw_sword", new CombatModeTransitionEmitter().emitWeaponDraw("sword"));
    }

    @Test
    void testShieldRaiseEmission() {
        assertEquals("combat.shield_raise", new CombatModeTransitionEmitter().emitShieldRaise());
    }

    @Test
    void testStanceChangeEmission() {
        assertEquals("combat.stance_defensive", new CombatModeTransitionEmitter().emitStanceChange("balanced", "defensive"));
    }

    @Test
    void testCombatStartEmission() {
        assertEquals("combat.start_multi:zombie", new CombatModeTransitionEmitter().emitCombatStart(3, "zombie"));
    }

    @Test
    void testCombatEndEmission() {
        assertEquals("combat.end_victory", new CombatModeTransitionEmitter().emitCombatEnd(true));
    }
}
