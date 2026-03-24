package dev.aicompanion.mod.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.combat.strategy.BossLootPredictor;
import org.junit.jupiter.api.Test;

final class BossLootPredictorTest {
    @Test
    void predictsWitherAndDragonBossLoot() {
        BossLootPredictor predictor = new BossLootPredictor();

        BossLootPredictor.LootPrediction wither = predictor.predict("minecraft:wither");
        BossLootPredictor.LootPrediction dragon = predictor.predict("ender dragon");

        assertEquals(1, wither.loot().get("nether_star"));
        assertEquals(50, wither.loot().get("experience"));
        assertEquals(1, dragon.loot().get("dragon_breath"));
        assertEquals(500, dragon.loot().get("experience"));
        assertTrue(dragon.rare());
    }

    @Test
    void returnsEmptyPredictionForUnknownBoss() {
        BossLootPredictor predictor = new BossLootPredictor();

        BossLootPredictor.LootPrediction prediction = predictor.predict("zombie");

        assertTrue(prediction.loot().isEmpty());
        assertEquals("combat:boss_loot:none", prediction.summaryCode());
    }
}
