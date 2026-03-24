package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class CombatVictoryEmitterV2Test {
    @Test
    void testVictoryCelebration() {
        assertEquals("combat.victory_boss:wither", new CombatVictoryEmitter().emitVictoryCelebration("wither", true));
    }
}
