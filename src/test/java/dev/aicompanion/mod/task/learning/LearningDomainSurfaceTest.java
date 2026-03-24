package dev.aicompanion.mod.task.learning;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.minecraft.nbt.NbtCompound;
import org.junit.jupiter.api.Test;

final class LearningDomainSurfaceTest {
    @Test
    void combatMiningAndBuildLearnersExposeWeightedRecommendations() {
        CombatStyleLearner combat = new CombatStyleLearner();
        for (int i = 0; i < 6; i++) {
            combat.recordCombat("strafe", "skeleton", true, 2);
            combat.recordCombat("melee", "skeleton", false, 7);
        }
        assertEquals("strafe", combat.getBestStyle("skeleton"));
        assertTrue(combat.shouldAdapt("melee", "skeleton"));

        MiningEfficiencyLearner mining = new MiningEfficiencyLearner();
        mining.recordObservation("diamond", -58, "cave", "iron_pickaxe", 120);
        mining.recordObservation("diamond", -57, "cave", "iron_pickaxe", 110);
        mining.recordObservation("diamond", -59, "deep_dark", "diamond_pickaxe", 80);
        assertTrue(mining.getOptimalDepth("diamond") <= -55);
        assertEquals("cave", mining.getPreferredBiome("diamond"));
        assertEquals("diamond_pickaxe", mining.getBestTool());

        BuildEfficiencyLearner build = new BuildEfficiencyLearner();
        build.record("house", List.of("floor", "wall", "roof"), 900, 0.02D, 0.01D);
        build.record("tower", List.of("base", "shaft", "top"), 1800, 0.09D, 0.12D);
        assertEquals(List.of("floor", "wall", "roof"), build.getBestOrder("house"));
        assertEquals("house", build.getPreferredBuildType());
    }

    @Test
    void farmGatheringTradeAndEnvironmentLearnersShareRecommendations() {
        FarmEfficiencyLearner farm = new FarmEfficiencyLearner();
        farm.record("wheat", 14, 900, "plains", "clear");
        farm.record("potato", 8, 1200, "taiga", "clear");
        assertEquals("wheat", farm.getBestCrop());
        assertEquals("wheat", farm.suggestCrop("plains", "clear"));

        GatheringEfficiencyLearner gathering = new GatheringEfficiencyLearner();
        gathering.recordGathering("iron", 24, 80, "cave_loop", "pickaxe", "day");
        gathering.recordGathering("iron", 18, 70, "cave_loop", "pickaxe", "day");
        assertEquals("cave_loop", gathering.getBestRoute("iron"));
        assertEquals("pickaxe", gathering.getBestTool("iron"));
        assertEquals("day", gathering.getBestTime("iron"));

        TradeEfficiencyLearner trade = new TradeEfficiencyLearner();
        trade.record("villager_a", 4.0D);
        trade.record("villager_a", 5.0D);
        trade.record("villager_b", 1.5D);
        assertEquals("villager_a", trade.getPreferredTrader());
        assertTrue(trade.getAverageProfit("villager_a") > trade.getAverageProfit("villager_b"));

        EnvironmentalLearningTracker environment = new EnvironmentalLearningTracker();
        environment.recordEnvironmentOutcome("desert", "clear", "day", "mine", true);
        environment.recordEnvironmentOutcome("desert", "clear", "day", "mine", true);
        environment.recordEnvironmentOutcome("desert", "clear", "day", "mine", false);
        environment.recordEnvironmentOutcome("desert", "clear", "day", "mine", true);
        assertTrue(environment.getSuccessRate("desert", "mine") > 0.6F);
        assertEquals("mine", environment.recommendTask("desert", "clear", "day"));
    }

    @Test
    void crossSessionPersistenceSupportsSaveIntervalsAndMigrationKeys() {
        LearningEngine engine = new LearningEngine();
        engine.recordTaskResult("mine_iron", true);
        LearningEventHistory history = new LearningEventHistory();
        history.recordEvent(new LearningEventHistory.LearningEvent("mining", "practice", 0.3F, 120L, "learning:mining"));

        CrossSessionPersistence persistence = new CrossSessionPersistence(engine, history);
        NbtCompound root = new NbtCompound();
        persistence.saveToNbt(root);

        assertTrue(persistence.serializedSizeWithinBudget(root));
        assertTrue(persistence.shouldSave(12000L, 0L));

        NbtCompound legacyRoot = new NbtCompound();
        legacyRoot.putInt("LearningPersistenceVersion", 1);
        assertTrue(persistence.needsMigration(legacyRoot));
    }
}
