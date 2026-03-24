package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class CombatDefeatEmitterTest {
    @Test void lowHealthReason() { assertEquals("combat:dialogue:defeat:low_health", new CombatDefeatEmitter().emitDefeatCode("low_health")); }
    @Test void overwhelmingReason() { assertEquals("combat:dialogue:defeat:overwhelming", new CombatDefeatEmitter().emitDefeatCode("overwhelming")); }
    @Test void invalidReason() { assertFalse(new CombatDefeatEmitter().isValidReason("other")); }
}
