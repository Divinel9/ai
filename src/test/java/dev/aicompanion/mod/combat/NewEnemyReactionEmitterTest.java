package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

final class NewEnemyReactionEmitterTest {
    @Test void newEnemyDetected() { assertTrue(new NewEnemyReactionEmitter().isNewEnemy("blaze", new HashSet<>())); }
    @Test void oldEnemyIgnored() { assertFalse(new NewEnemyReactionEmitter().isNewEnemy("zombie", new HashSet<>(Set.of("zombie")))); }
    @Test void curiousCode() { assertEquals("combat:new_enemy:curious:blaze", new NewEnemyReactionEmitter().emitNewEnemyCode("blaze","CURIOUS")); }
}
