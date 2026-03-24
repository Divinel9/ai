package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

final class LootReportEmitterTest {
    @Test void formatsLootMap() { Map<String,Integer> loot = new LinkedHashMap<>(); loot.put("rotten_flesh",3); loot.put("iron_sword",1); assertEquals("combat:loot_report:rotten_flesh:3,iron_sword:1", new LootReportEmitter().emitLootReport(loot)); }
    @Test void emptyLoot() { assertEquals("combat:loot_report:none", new LootReportEmitter().emitLootReport(Map.of())); }
    @Test void capsAtFiveItems() { Map<String,Integer> loot = new LinkedHashMap<>(); for(int i=0;i<6;i++) loot.put("item"+i,i); assertTrue(new LootReportEmitter().emitLootReport(loot).split(",").length <= 5); }
}
