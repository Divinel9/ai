package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class CreeperAlertEmitterTest {
    @Test void alertWithinRange() { assertTrue(new CreeperAlertEmitter().checkCreeper("creeper", 8.0D).isPresent()); }
    @Test void noAlertForZombie() { assertTrue(new CreeperAlertEmitter().checkCreeper("zombie", 5.0D).isEmpty()); }
    @Test void fusingCode() { CreeperAlertEmitter e = new CreeperAlertEmitter(); assertEquals("combat:alert:creeper_fusing", e.emitFusingCode()); }
}
