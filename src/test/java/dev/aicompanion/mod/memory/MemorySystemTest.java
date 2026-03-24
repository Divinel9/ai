package dev.aicompanion.mod.memory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.behavior.CompanionBehaviorSettings;
import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

final class MemorySystemTest {
    @Test
    void persistsPointsOfInterestAndActionOutcomes() {
        MemorySystem memorySystem = new MemorySystem();
        BlockPos poiPos = new BlockPos(4, 64, 9);
        memorySystem.rememberPointOfInterest("workstation", "nearby workstation", poiPos, 120L);
        memorySystem.recordActionOutcome("explore_area", true, 140L, poiPos, "Exploration succeeded");
        memorySystem.recordActionOutcome("explore_area", false, 180L, poiPos, "Exploration failed");

        NbtCompound nbt = new NbtCompound();
        memorySystem.writeNbt(nbt);

        MemorySystem restored = new MemorySystem();
        restored.readNbt(nbt);

        assertEquals(1, restored.snapshotPointsOfInterest().size());
        assertEquals("workstation", restored.snapshotPointsOfInterest().getFirst().kind());
        assertEquals(poiPos, restored.snapshotPointsOfInterest().getFirst().position());
        assertEquals(1, restored.getActionOutcome("explore_area").successCount());
        assertEquals(1, restored.getActionOutcome("explore_area").failureCount());
    }

    @Test
    void keepsMoreReliableOutcomeBiasAboveUnknownDefault() {
        MemorySystem memorySystem = new MemorySystem();
        BlockPos pos = new BlockPos(0, 64, 0);
        memorySystem.recordActionOutcome("gather_wood", true, 10L, pos, "ok");
        memorySystem.recordActionOutcome("gather_wood", true, 20L, pos, "ok");
        memorySystem.recordActionOutcome("gather_wood", false, 30L, pos, "fail");

        assertTrue(memorySystem.getActionOutcome("gather_wood").successRate() > 0.5D);
    }

    @Test
    void findsNearestPointOfInterestAndAggregatesSuccessRates() {
        MemorySystem memorySystem = new MemorySystem();
        BlockPos origin = new BlockPos(0, 64, 0);
        memorySystem.rememberPointOfInterest("farm", "farm-a", new BlockPos(2, 64, 2), 10L);
        memorySystem.rememberPointOfInterest("farm", "farm-b", new BlockPos(20, 64, 20), 12L);
        memorySystem.recordActionOutcome("farm_harvest", true, 10L, origin, "ok");
        memorySystem.recordActionOutcome("farm_plant", false, 12L, origin, "fail");

        assertEquals(new BlockPos(2, 64, 2), memorySystem.findNearestPointOfInterest("farm", origin, 8.0D).orElseThrow().position());
        assertTrue(memorySystem.getAverageSuccessRate("farm_") > 0.0D);
    }

    @Test
    void summarizesRecentTradeObservations() {
        MemorySystem memorySystem = new MemorySystem();
        BlockPos origin = new BlockPos(0, 64, 0);
        memorySystem.record(MemoryEventType.OBSERVATION, "Checked nearby merchant offers: farmer -> Bread", 3, 10L, origin);
        memorySystem.record(MemoryEventType.OBSERVATION, "Checked nearby merchant offers: toolsmith -> Iron Pickaxe", 3, 20L, origin);
        memorySystem.record(MemoryEventType.OBSERVATION, "Ranked nearby merchant offers: toolsmith -> Iron Pickaxe score=9.0", 2, 20L, origin);

        assertEquals("Checked nearby merchant offers: toolsmith -> Iron Pickaxe", memorySystem.summarizeRecentTradeObservations(1).getFirst());
        assertEquals("Ranked nearby merchant offers: toolsmith -> Iron Pickaxe score=9.0", memorySystem.summarizeRankedTradeObservations(1).getFirst());
    }

    @Test
    void summarizesRecentExplorationObservations() {
        MemorySystem memorySystem = new MemorySystem();
        BlockPos origin = new BlockPos(0, 64, 0);
        memorySystem.record(MemoryEventType.OBSERVATION, "Scouted nearby cave sector around 4,64,4 and found a usable lead", 2, 10L, origin);
        memorySystem.record(MemoryEventType.OBSERVATION, "Scouted nearby forest sector around 8,64,8 but found no strong lead yet", 1, 20L, origin);

        assertEquals(
            "Scouted nearby forest sector around 8,64,8 but found no strong lead yet",
            memorySystem.summarizeRecentExplorationObservations(1).getFirst()
        );
    }

    @Test
    void computesExplorationTargetConfidenceFromFoundAndEmptyHistory() {
        MemorySystem memorySystem = new MemorySystem();
        BlockPos origin = new BlockPos(0, 64, 0);
        memorySystem.recordActionOutcome("explore_target_cave_found", true, 10L, origin, "found cave lead");
        memorySystem.recordActionOutcome("explore_target_cave_found", true, 20L, origin, "found cave lead");
        memorySystem.recordActionOutcome("explore_target_cave_empty", false, 30L, origin, "empty cave sector");

        assertTrue(memorySystem.getExplorationTargetConfidence("cave") > 0.5D);
        assertEquals(1, memorySystem.getExplorationTargetMissCount("cave"));
    }

    @Test
    void summarizesRecentPlannerTelemetry() {
        MemorySystem memorySystem = new MemorySystem();
        BlockPos origin = new BlockPos(0, 64, 0);
        memorySystem.record(MemoryEventType.OBSERVATION, "Planner selected: explore-cave | target=cave | picked explore-cave(4.25) over gather-wood(3.10) | candidates=explore-cave=4.25 | gather-wood=3.10", 2, 10L, origin);
        memorySystem.record(MemoryEventType.OBSERVATION, "Planner selected: gather-wood | resource=wood | picked gather-wood(4.10) over observe(2.00) | candidates=gather-wood=4.10 | observe=2.00", 2, 20L, origin);

        assertTrue(memorySystem.summarizeRecentPlannerTelemetry(1).getFirst().contains("gather-wood"));
        assertTrue(memorySystem.summarizePlannerTrend(5).contains("gather-woodx1"));
    }

    @Test
    void summarizesPlannerStabilityFromRecentSelections() {
        MemorySystem memorySystem = new MemorySystem();
        BlockPos origin = new BlockPos(0, 64, 0);
        memorySystem.record(MemoryEventType.OBSERVATION, "Planner selected: gather-wood | resource=wood", 2, 10L, origin);
        memorySystem.record(MemoryEventType.OBSERVATION, "Planner selected: gather-wood | resource=wood", 2, 20L, origin);
        memorySystem.record(MemoryEventType.OBSERVATION, "Planner selected: explore-cave | target=cave", 2, 30L, origin);

        assertTrue(memorySystem.summarizePlannerStability(5).contains("focus=explore-cave"));
        assertEquals(1, memorySystem.latestPlannerDirectiveStreak(5));
        assertEquals(1, memorySystem.countPlannerDirectiveSwitches(5));
    }

    @Test
    void summarizesRecentActionFailures() {
        MemorySystem memorySystem = new MemorySystem();
        BlockPos origin = new BlockPos(0, 64, 0);
        memorySystem.record(MemoryEventType.ACTION_OUTCOME, "Action failed: gather_resource", 4, 10L, origin);
        memorySystem.record(MemoryEventType.ACTION_OUTCOME, "Nearby container could not accept carried resources", 4, 20L, origin);

        assertTrue(memorySystem.summarizeRecentActionFailures(1).getFirst().contains("Nearby container"));
    }

    @Test
    void summarizesExplorationGatherAndFarmTrends() {
        MemorySystem memorySystem = new MemorySystem();
        BlockPos origin = new BlockPos(0, 64, 0);
        memorySystem.recordActionOutcome("explore_target_cave_found", true, 10L, origin, "found cave lead");
        memorySystem.recordActionOutcome("explore_target_cave_empty", false, 20L, origin, "empty cave sector");
        memorySystem.recordActionOutcome("gather_wood", true, 30L, origin, "wood ok");
        memorySystem.recordActionOutcome("gather_wood", false, 40L, origin, "wood fail");
        memorySystem.recordActionOutcome("farm_harvest_wheat", true, 50L, origin, "wheat ok");
        memorySystem.recordActionOutcome("farm_plant_wheat", false, 60L, origin, "wheat fail");

        assertTrue(memorySystem.summarizeExplorationTargetTrend(3).contains("cave="));
        assertTrue(memorySystem.summarizeGatherResourceTrend(3).contains("wood="));
        assertTrue(memorySystem.summarizeFarmingTargetTrend(3).contains("wheat="));
    }

    @Test
    void persistsStrategyValuesAndSummaries() {
        MemorySystem memorySystem = new MemorySystem();
        BlockPos origin = new BlockPos(0, 64, 0);
        memorySystem.recordStrategyValue("gather_wood", 1.20D, 10L, origin, "wood positive");
        memorySystem.recordStrategyValue("gather_wood", -0.20D, 20L, origin, "wood small risk");
        memorySystem.recordStrategyValue("explore_cave", -1.00D, 30L, origin, "cave danger");

        assertTrue(memorySystem.getStrategyValue("gather_wood") > 0.0D);
        String strategyTrend = memorySystem.summarizeStrategyValueTrend(2);
        assertTrue(strategyTrend.contains("gather_wood=") || strategyTrend.contains("explore_cave="));

        NbtCompound nbt = new NbtCompound();
        memorySystem.writeNbt(nbt);

        MemorySystem restored = new MemorySystem();
        restored.readNbt(nbt);
        assertTrue(restored.getStrategyValue("gather_wood") > 0.0D);
        assertTrue(restored.getStrategyValue("explore_cave") < 0.0D);
    }

    @Test
    void summarizesReusableAndAvoidedStrategiesForPlannerSemantics() {
        MemorySystem memorySystem = new MemorySystem();
        BlockPos origin = new BlockPos(0, 64, 0);
        memorySystem.recordStrategyValue("inventory_deliver_to_owner", 1.80D, 10L, origin, "owner handoff good");
        memorySystem.recordStrategyValue("gather_wood", 0.80D, 20L, origin, "wood good");
        memorySystem.recordStrategyValue("explore_cave", -1.20D, 30L, origin, "cave danger");
        memorySystem.recordStrategyValue("farm_wheat", -0.60D, 40L, origin, "wheat poor");

        String reusable = memorySystem.summarizeTopStrategyValues(2, true, "inventory_", "gather_", "farm_", "explore_");
        String avoid = memorySystem.summarizeTopStrategyValues(2, false, "inventory_", "gather_", "farm_", "explore_");

        assertTrue(reusable.contains("inventory_deliver_to_owner="));
        assertTrue(reusable.contains("gather_wood="));
        assertTrue(avoid.contains("explore_cave="));
        assertTrue(avoid.contains("farm_wheat="));
    }

    @Test
    void persistsActionCooldowns() {
        MemorySystem memorySystem = new MemorySystem();
        memorySystem.setActionCooldown("gather_resource", 220L);

        NbtCompound nbt = new NbtCompound();
        memorySystem.writeNbt(nbt);

        MemorySystem restored = new MemorySystem();
        restored.readNbt(nbt);

        assertTrue(restored.isActionOnCooldown("gather_resource", 200L));
        assertEquals(20L, restored.getActionCooldownRemaining("gather_resource", 200L));
    }

    @Test
    void aggregatesOwnerAndContainerHandoffHistoriesSeparately() {
        MemorySystem memorySystem = new MemorySystem();
        BlockPos origin = new BlockPos(0, 64, 0);
        memorySystem.recordActionOutcome("inventory_store_owner", true, 10L, origin, "owner ok");
        memorySystem.recordActionOutcome("inventory_store_owner", true, 20L, origin, "owner ok");
        memorySystem.recordActionOutcome("inventory_store_container", false, 30L, origin, "container fail");

        assertTrue(memorySystem.getActionOutcome("inventory_store_owner").successRate() > 0.5D);
        assertTrue(memorySystem.getActionOutcome("inventory_store_container").successRate() < 0.5D);
        assertTrue(memorySystem.getAverageSuccessRate("inventory_store_") > 0.0D);
    }

    @Test
    void blacklistsRepeatedGatherFailuresByPosition() {
        MemorySystem memorySystem = new MemorySystem();
        BlockPos pos = new BlockPos(4, 64, 4);

        memorySystem.recordGatherFailure(pos, 10L);
        memorySystem.recordGatherFailure(pos, 20L);
        memorySystem.recordGatherFailure(pos, 30L);

        assertTrue(memorySystem.isBlacklisted(pos, 31L));
        assertTrue(memorySystem.findRecentEvents("observation", 1).isEmpty());
    }

    @Test
    void remembersVisitedChunksByPosition() {
        MemorySystem memorySystem = new MemorySystem();
        BlockPos pos = new BlockPos(17, 64, 17);

        memorySystem.recordVisitedPosition(pos);

        assertTrue(memorySystem.hasVisited(new BlockPos(31, 70, 31)));
    }

    @Test
    void keepsTimelineInReverseChronologicalOrder() {
        MemorySystem memorySystem = new MemorySystem();
        memorySystem.recordTimedEvent("gather", "pickup:coal", 10L);
        memorySystem.recordTimedEvent("gather", "pickup:iron_ingot", 30L);

        assertEquals("gather@30:pickup:iron_ingot", memorySystem.getTimeline(1).getFirst());
    }

    @Test
    void tracksAssociationsSymmetrically() {
        MemorySystem memorySystem = new MemorySystem();
        BlockPos pos = new BlockPos(8, 64, 8);
        memorySystem.recordAssociation("iron_ingot", "coal", pos);
        memorySystem.recordAssociation("iron_ingot", "coal", pos);

        assertEquals(2, memorySystem.getAssociations("iron_ingot").get("coal"));
        assertEquals(2, memorySystem.getAssociations("coal").get("iron_ingot"));
    }

    @Test
    void decaysImportanceForOldUnpinnedMemories() {
        MemorySystem memorySystem = new MemorySystem();
        BlockPos pos = BlockPos.ORIGIN;
        memorySystem.record(MemoryEventType.OBSERVATION, "old-memory", 10, 0L, pos);

        memorySystem.decayImportance(MemorySystem.CONFIDENCE_DECAY_INTERVAL_TICKS * 10L);

        assertTrue(memorySystem.buildMemoryContext(1).containsValue("old-memory"));
    }

    @Test
    void compressionReplacesManyObservationsWithSummary() {
        MemorySystem memorySystem = new MemorySystem();
        BlockPos pos = BlockPos.ORIGIN;
        for (int i = 0; i < 21; i++) {
            memorySystem.record(MemoryEventType.OBSERVATION, "obs-" + i, 1, i, pos);
        }

        String summary = memorySystem.compressMemories("observation", 20);

        assertEquals("memory:compressed:type=observation:count=21", summary);
        assertEquals(1, memorySystem.findByType("observation", 10).size());
    }

    @Test
    void pinnedMemoriesSurviveDecayCycle() {
        MemorySystem memorySystem = new MemorySystem();
        BlockPos pos = BlockPos.ORIGIN;
        memorySystem.record(MemoryEventType.OBSERVATION, "pinned-memory", 10, 0L, pos);
        memorySystem.pinMemory("OBSERVATION:0:pinned-memory");

        memorySystem.decayImportance(MemorySystem.CONFIDENCE_DECAY_INTERVAL_TICKS * 10L);

        assertTrue(memorySystem.buildMemoryContext(1).containsValue("pinned-memory"));
    }

    @Test
    void predictsNearbyResourceFromGatherHistory() {
        MemorySystem memorySystem = new MemorySystem();
        BlockPos area = new BlockPos(0, 64, 0);
        memorySystem.record(MemoryEventType.OBSERVATION, "gather:pickup:item=iron_ingot:count=1", 2, 10L, area);
        memorySystem.record(MemoryEventType.OBSERVATION, "gather:pickup:item=iron_ingot:count=1", 2, 20L, area);
        memorySystem.record(MemoryEventType.OBSERVATION, "gather:pickup:item=iron_ingot:count=1", 2, 30L, area);

        assertEquals("memory:predict:iron_ingot:high", memorySystem.predictResource(area));
    }

    @Test
    void buildsBoundedMemoryContext() {
        MemorySystem memorySystem = new MemorySystem();
        BlockPos pos = BlockPos.ORIGIN;
        memorySystem.record(MemoryEventType.OBSERVATION, "a", 1, 10L, pos);
        memorySystem.record(MemoryEventType.OBSERVATION, "b", 1, 20L, pos);

        assertEquals(1, memorySystem.buildMemoryContext(1).size());
    }

    @Test
    void testFullNbtSerialization() {
        MemorySystem system = new MemorySystem();
        system.record(MemoryEventType.OBSERVATION, "mine ore", 3, 20L, BlockPos.ORIGIN);
        system.recordPlayerFeedback("gather", true, 40L);

        NbtCompound nbt = new NbtCompound();
        system.writeFullMemoryNbt(nbt);

        MemorySystem restored = new MemorySystem();
        restored.readFullMemoryNbt(nbt);

        assertEquals(MemorySystem.MEMORY_NBT_VERSION, nbt.getInt("MemoryNbtVersion"));
        assertEquals(system.snapshot().size(), restored.snapshot().size());
        assertTrue(restored.getPlayerFeedbackAdjustment("gather") > 0.0F);
    }

    @Test
    void testMemoryIntelligenceTick() {
        MemorySystem system = new MemorySystem();
        system.record(MemoryEventType.OBSERVATION, "mine ore vein", 2, 10L, BlockPos.ORIGIN);
        system.record(MemoryEventType.OBSERVATION, "mine diamond ore", 3, 20L, BlockPos.ORIGIN);

        CompanionBehaviorSettings settings = new CompanionBehaviorSettings();
        settings.setLastInventorySummary("12xcoal");

        PlayerPreferenceModel preferenceModel = new PlayerPreferenceModel();
        preferenceModel.updatePreference("activity", "gather", 1.0F);
        LearningEpisodeTracker tracker = new LearningEpisodeTracker();
        for (int i = 0; i < 5; i++) {
            tracker.recordEpisodeResult("gather", true, 1.0F);
        }

        CompanionEntity companion = Mockito.mock(CompanionEntity.class);
        Mockito.when(companion.getBehaviorSettings()).thenReturn(settings);
        Mockito.when(companion.getPlayerPreferenceModel()).thenReturn(preferenceModel);
        Mockito.when(companion.getLearningEpisodeTracker()).thenReturn(tracker);

        system.tickMemoryIntelligence(companion, 40L);

        assertTrue(system.findRecentEvents(MemoryEventType.EVALUATION, 5).stream()
            .anyMatch(event -> event.summary().startsWith("memory:intelligence:")));
        assertTrue(system.findRecentEvents(MemoryEventType.OBSERVATION, 5).stream()
            .anyMatch(event -> event.summary().startsWith("inventory:delta.gained:coal")));
    }

    @Test
    void remembersChestCategories() {
        MemorySystem system = new MemorySystem();
        BlockPos chest = new BlockPos(8, 64, 8);

        system.rememberChestCategory(chest, "chest.blocks", 60L);

        assertEquals("chest.blocks", system.findChestCategory(chest).orElseThrow());
        assertEquals(chest, system.findKnownChestsByCategory("chest.blocks", BlockPos.ORIGIN, 32.0D).getFirst());
    }
}
