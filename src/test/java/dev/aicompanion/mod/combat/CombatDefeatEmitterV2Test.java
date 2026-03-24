package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class CombatDefeatEmitterV2Test {
    @Test
    void testDefeatStatus() {
        assertEquals("combat.defeat_revenge:wither", new CombatDefeatEmitter().emitDefeatStatus("wither"));
    }
}
