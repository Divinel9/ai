package dev.aicompanion.mod.observation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.observation.autonomy.AnimalOvercrowdingDetector;
import dev.aicompanion.mod.observation.autonomy.CreeperDistanceKeeper;
import dev.aicompanion.mod.observation.autonomy.DangerWarningProposer;
import dev.aicompanion.mod.observation.autonomy.FallPreventionChecker;
import dev.aicompanion.mod.observation.autonomy.HarvestDetector;
import dev.aicompanion.mod.observation.autonomy.InventoryFullDetector;
import dev.aicompanion.mod.observation.autonomy.ItemDiscoveryReporter;
import dev.aicompanion.mod.observation.autonomy.LavaAvoidancePlanner;
import dev.aicompanion.mod.observation.autonomy.LowHealthWarner;
import dev.aicompanion.mod.observation.autonomy.StructureDiscoveryReporter;
import dev.aicompanion.mod.observation.autonomy.ThreatRetreatDecider;
import dev.aicompanion.mod.observation.autonomy.ToolDurabilityWarner;
import dev.aicompanion.mod.observation.autonomy.VillagerDetector;
import dev.aicompanion.mod.observation.autonomy.WaterEscapePlanner;
import dev.aicompanion.mod.observation.autonomy.WeatherPreparationSuggester;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ObservationAutonomyPhase51Test {
    @Test
    void level2DangerDecidersReturnExpectedCodes() {
        ThreatRetreatDecider retreat = new ThreatRetreatDecider();
        LavaAvoidancePlanner lava = new LavaAvoidancePlanner();
        CreeperDistanceKeeper creeper = new CreeperDistanceKeeper();
        FallPreventionChecker fall = new FallPreventionChecker();
        WaterEscapePlanner water = new WaterEscapePlanner();

        assertEquals("retreat", retreat.decide(5, 0.3D, 0.8D));
        assertEquals("engage", retreat.decide(1, 0.8D, 0.8D));
        assertTrue(lava.planDetour(List.of("stone", "lava", "dirt")).isPresent());
        assertTrue(creeper.evaluate("creeper", 3.0D).isPresent());
        assertFalse(creeper.evaluate("zombie", 3.0D).isPresent());
        assertTrue(fall.checkFallDanger(5));
        assertFalse(fall.checkFallDanger(2));
        assertTrue(water.isSubmerged(true, true));
        assertFalse(water.isSubmerged(true, false));
        assertEquals("danger", creeper.level(3.0D));
        assertEquals("observation:fall_danger:direction=forward:depth=5", fall.emitCode(5));
        assertEquals("observation:underwater:escape_direction=up:distance=1", water.emitCode());
    }

    @Test
    void level3SuggestionHelpersDetectHarvestVillagerDangerItemAndWeather() {
        HarvestDetector harvest = new HarvestDetector();
        VillagerDetector villager = new VillagerDetector();
        DangerWarningProposer danger = new DangerWarningProposer();
        ItemDiscoveryReporter items = new ItemDiscoveryReporter();
        WeatherPreparationSuggester weather = new WeatherPreparationSuggester();

        assertTrue(harvest.detectMatureCrops(List.of("wheat_age_7", "wheat_age_7", "dirt")).isPresent());
        assertFalse(harvest.detectMatureCrops(List.of("wheat_age_3")).isPresent());
        assertTrue(villager.detectVillager(List.of("villager", "cow")).isPresent());
        assertFalse(villager.detectVillager(List.of("cow", "pig")).isPresent());
        assertTrue(danger.evaluateDanger(true, "clear", 3).isPresent());
        assertTrue(danger.evaluateCompoundDanger(true, true, 3).isPresent());
        assertFalse(danger.evaluateDanger(false, "clear", 0).isPresent());
        assertTrue(items.detectValuableItems(List.of("diamond", "dirt")).isPresent());
        assertFalse(items.detectValuableItems(List.of("dirt", "cobblestone")).isPresent());
        assertTrue(weather.suggest("rain", false).isPresent());
        assertFalse(weather.suggest("clear", false).isPresent());
    }

    @Test
    void level3ReportersAndWarningsDetectStructureCrowdingInventoryToolAndHealth() {
        StructureDiscoveryReporter structure = new StructureDiscoveryReporter();
        AnimalOvercrowdingDetector crowding = new AnimalOvercrowdingDetector();
        InventoryFullDetector inventory = new InventoryFullDetector();
        ToolDurabilityWarner durability = new ToolDurabilityWarner();
        LowHealthWarner health = new LowHealthWarner();

        assertEquals("observation:structure:library", structure.detectStructure(List.of("bookshelf", "stone")).orElseThrow());
        assertEquals("observation:animal_overcrowding:type=cow:count=15", crowding.detect(Map.of("cow", 15)).orElseThrow());
        assertTrue(inventory.check(2).isPresent());
        assertTrue(inventory.check(3).isPresent());
        assertFalse(inventory.check(10).isPresent());
        assertTrue(durability.check("iron_pickaxe", 20, 200).isPresent());
        assertFalse(durability.check(100, 200).isPresent());
        assertTrue(health.check(0.2D).isPresent());
        assertFalse(health.check(0.3D).isPresent());
        assertEquals("observation:harvest_ready:crop=wheat:count=2:estimated_yield=4", new HarvestDetector().emitSuggestion("wheat", 2));
    }
}
