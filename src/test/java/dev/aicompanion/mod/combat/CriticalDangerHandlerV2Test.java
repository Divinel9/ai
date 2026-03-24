package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class CriticalDangerHandlerV2Test {
    @Test
    void testNearDeathStatus() {
        assertEquals("combat.near_death:remaining=4", new CriticalDangerHandler().emitNearDeathStatus(0.04D, 4));
    }
}
