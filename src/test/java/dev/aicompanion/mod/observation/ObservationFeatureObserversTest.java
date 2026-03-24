package dev.aicompanion.mod.observation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.observation.resource.CropGrowthObserver.CropStatus;
import java.util.List;
import java.util.Map;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class ObservationFeatureObserversTest {
    @Test
    void worldFeatureObserversProduceStructuredStatusCodes() {
        assertEquals(
            "observation:water_body:type=lake:blocks=14:flowing=false:access=safe",
            WaterBodyDetector.detect(java.util.Collections.nCopies(14, "water"), false).statusCode()
        );
        assertEquals(
            "observation:village_report:confirmed=true:villagers=6:beds=4:workstations=3:bell=true:activity=settled",
            VillageDetector.analyze(6, 4, 3, true).statusCode()
        );
        assertEquals(
            "observation:ruin_detected:type=trail_ruin:decay=30:relics=2:loot=true",
            RuinDetector.analyze(List.of("mossy_stone_bricks", "cracked_stone_bricks", "suspicious_gravel", "chest")).statusCode()
        );
        assertEquals(
            "observation:ore_exposure:ore=diamond_ore:count=3:priority=critical:reachable=true",
            OreExposureDetector.analyze(Map.of("diamond_ore", 2, "iron_ore", 1), true).statusCode()
        );
        assertEquals(
            "observation:plant_growth:type=wheat:stage=7:max_stage=7:growth=100:mature=true:condition=ready",
            PlantGrowthObserver.observe("wheat", 7, 7, true, true).statusCode()
        );
        assertEquals(
            "observation:animal_behavior:type=cow:count=5:behavior=feeding:juvenile=true:breeding_ready=true",
            AnimalBehaviorObserver.observe("cow", 5, 0, 3, true).statusCode()
        );
        assertEquals(
            "observation:build_style:style=technical:palette=3:score=57:dominant_material=oak_planks",
            PlayerBuildStyleAnalyzer.analyze(List.of("oak_planks", "oak_planks", "stone", "glass"), 4, 3).statusCode()
        );
        assertEquals(
            "observation:chest_content:items=80:unique=2:value=high:top=iron_ingot",
            ChestContentScanner.scan(Map.of("iron_ingot", 48, "bread", 32)).statusCode()
        );
    }

    @Test
    void utilityAndCycleObserversProduceStructuredStatusCodes() {
        assertEquals(
            "observation:redstone_circuit:type=clock:sources=1:logic=2:power=12:active=true",
            RedstoneCircuitDetector.analyze(1, 5, 2, 0, 12).statusCode()
        );
        assertEquals(
            "observation:spawner_detector:mob=zombie:active=2:severity=66:action=disable",
            SpawnerDetector.detect("zombie", 2, true, 2).statusCode()
        );
        assertEquals(
            "observation:portal_status:type=nether:active=true:destination=nether:risk=medium",
            PortalStatusObserver.observe("nether", true, false, true, false).statusCode()
        );
        assertEquals(
            "observation:enchantment_table:bookshelves=15:power=30:lapis=4:readiness=maxed",
            EnchantmentTableObserver.observe(15, 4).statusCode()
        );
        assertEquals(
            "observation:brewing_stand:bottles=3:ingredient=nether_wart:fuel=20:brew_time=120:state=brewing",
            BrewingStandObserver.observe(3, "nether_wart", 20, 120).statusCode()
        );
        assertEquals(
            "observation:furnace_status:type=blast_furnace:input=iron_ore:lit=true:fuel=12:progress=50:mode=smelting",
            FurnaceStatusObserver.observe("blast_furnace", "iron_ore", true, 12, 100, 200).statusCode()
        );
        assertEquals(
            "observation:crop_maturity:total=3:mature=2:pct=67:crop=wheat:ready=true",
            CropMaturityObserver.observe(List.of(
                new CropStatus(BlockPos.ORIGIN, "wheat", 7, 7, true),
                new CropStatus(new BlockPos(1, 64, 0), "wheat", 7, 7, true),
                new CropStatus(new BlockPos(2, 64, 0), "carrot", 3, 7, false)
            )).statusCode()
        );
        assertEquals(
            "observation:daylight_cycle:phase=night:ticks_into=1000:ticks_until=10000:transition=dawn:night=true",
            DaylightCycleTracker.track(14000L, 13000L).statusCode()
        );
    }

    @Test
    void observationSystemFeatureFormatterKeepsFeatureDigestReadable() {
        String details = ObservationSystem.formatFeatureDetails(
            WaterBodyDetector.detect(List.of("water", "water", "water", "water"), false),
            VillageDetector.analyze(4, 2, 2, true),
            PortalStatusObserver.observe("nether", true, false, false, true),
            SpawnerDetector.detect("skeleton", 1, false, 1)
        );

        assertTrue(details.contains("water=type=stream,blocks=4,flowing=false,access=safe"));
        assertTrue(details.contains("village=confirmed=true,villagers=4,beds=2,activity=settled"));
        assertTrue(details.contains("portal=type=nether,active=true,dest=nether,risk=low"));
        assertTrue(details.contains("spawner=mob=skeleton,active=1,severity=33,action=observe"));
    }
}
