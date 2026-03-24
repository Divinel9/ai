package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class BossMobDetectorTest {
    @Test void witherIsBoss() { assertTrue(new BossMobDetector().isBoss("wither")); }
    @Test void zombieIsNotBoss() { assertFalse(new BossMobDetector().isBoss("zombie")); }
    @Test void emitsBossAlert() { assertEquals("combat:alert:boss:ender_dragon", new BossMobDetector().emitBossAlert("ender_dragon")); }
}
