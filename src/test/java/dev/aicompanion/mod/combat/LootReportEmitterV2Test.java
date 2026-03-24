package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class LootReportEmitterV2Test {
    @Test
    void testLootReportEmission() {
        assertEquals("combat.loot_rare:count=2", new LootReportEmitter().emitLootReport(2, true));
    }
}
