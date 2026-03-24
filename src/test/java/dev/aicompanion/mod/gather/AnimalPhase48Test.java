package dev.aicompanion.mod.gather;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

final class AnimalPhase48Test {
    @Test
    void penDesignAndBreedOptimizerContractsHold() {
        PenDesigner designer = new PenDesigner();
        BreedingOptimizer optimizer = new BreedingOptimizer();
        PenDesigner.PenBlueprint blueprint = designer.designPen("cow", 5);

        assertTrue(blueprint.width() * blueprint.depth() >= 20);
        assertTrue(blueprint.blocks().stream().anyMatch(block -> block.blockType().equals("fence")));
        assertTrue(optimizer.shouldBreed("cow", 3, 5));
        assertFalse(optimizer.shouldBreed("cow", 5, 5));
        assertTrue(optimizer.isCooldownOver(0L, 6000L));
        assertTrue(optimizer.selectPair(List.of("a", "b")).isPresent());
    }

    @Test
    void generationAndStatsDashboardHelpersStayStable() {
        GenerationTracker generationTracker = new GenerationTracker();
        AnimalStatsDashboard dashboard = new AnimalStatsDashboard();

        generationTracker.registerOriginal("cow_a");
        generationTracker.registerOriginal("cow_b");
        generationTracker.recordBirth("cow_child", "cow_a", "cow_b");
        assertEquals(0, generationTracker.getGeneration("cow_a"));
        assertEquals(1, generationTracker.getGeneration("cow_child"));

        AnimalStatsDashboard.AnimalStats stats = dashboard.getStats(Map.of("cow", 5, "sheep", 5), Map.of("wool", 4, "milk", 2));
        assertEquals(10, stats.totalAnimals());
        assertEquals(0.5D, stats.distribution().get("cow"));
        assertEquals("animal:stats:total=10:products=6", dashboard.toStatusCode(stats));
        assertEquals(
            "animal:farm:type=cow:pen_area=20:animal:stats:total=10:products=6",
            AnimalTaskController.animalFarmStatusCode("cow", 20, dashboard.toStatusCode(stats))
        );
    }

    @Test
    void productProtectionAndFestivalHelpersStayStable() {
        AnimalProductHarvester harvester = new AnimalProductHarvester();
        AnimalProtectionSystem protectionSystem = new AnimalProtectionSystem();
        AnimalFestival festival = new AnimalFestival();

        assertTrue(harvester.shouldHarvest("wool", 0L, 13000L));
        assertFalse(harvester.shouldHarvest("milk", 0L, 3000L));
        assertEquals("animal:harvest:product=milk:count=1", harvester.emitHarvestCode("milk", 1));
        assertEquals("animal:harvest:cooldown:product=milk:remaining=3000", harvester.cooldownStatusCode("milk", 3000L));

        assertTrue(protectionSystem.detectThreat(2, 8.0D));
        assertFalse(protectionSystem.detectThreat(0, 20.0D));
        assertTrue(protectionSystem.shouldLockGate(true));
        assertEquals("animal:protect:pen=cow:threat=hostile", protectionSystem.emitProtectionCode("cow", "hostile"));

        assertEquals(java.util.Optional.of("herd_milestone"), festival.checkFestival(50, 10));
        assertEquals(java.util.Optional.of("production_milestone"), festival.checkFestival(10, 100));
        assertEquals("animal:festival:type=production_milestone:count=100", festival.emitFestivalCode("production_milestone", 100));
    }
}
