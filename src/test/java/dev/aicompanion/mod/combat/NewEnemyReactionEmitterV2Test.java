package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class NewEnemyReactionEmitterV2Test {
    @Test
    void testNewEnemyReaction() {
        assertEquals("combat.new_enemy_curious:warden", new NewEnemyReactionEmitter().emitNewEnemyReaction("warden", true));
    }
}
