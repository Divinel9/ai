package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;
import org.junit.jupiter.api.Test;

final class CombatVictoryEmitterTest {
    @Test void emitsKnownCode() { assertTrue(new CombatVictoryEmitter().emitVictoryCode(new Random(1L)).startsWith("combat:dialogue:victory:")); }
    @Test void avoidsImmediateDuplicate() { CombatVictoryEmitter e = new CombatVictoryEmitter(); assertNotEquals(e.emitVictoryCode(new Random(0L)), e.emitVictoryCode(new Random(0L))); }
    @Test void hasFiveVariants() { assertTrue(new CombatVictoryEmitter().getVariantCount() >= 5); }
}
