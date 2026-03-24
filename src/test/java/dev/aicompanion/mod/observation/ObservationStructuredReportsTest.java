package dev.aicompanion.mod.observation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.aicompanion.mod.observation.scanner.WeatherForecast;
import java.util.List;
import java.util.Map;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.Test;

final class ObservationStructuredReportsTest {
    @Test
    void entityBiomeAndResourceReportsProduceStructuredStatusCodes() {
        EntityClassificationReport entities = EntityClassificationReport.analyze(List.of("minecraft:zombie", "skeleton", "cow", "wolf"));
        BiomeAnalysisReport biomes = BiomeAnalysisReport.analyze(List.of("minecraft:plains", "plains", "river", "plains"));
        ResourceScanReport resources = ResourceScanReport.scan(List.of("iron_ore", "oak_log", "oak_log", "water", "chest"));

        assertEquals(
            "observation:entity_classification:total=4:hostile=2:passive=1:neutral=1:boss=0:tameable=0:dominant_category=hostile:dominant_entity=zombie",
            entities.statusCode()
        );
        assertEquals(
            "observation:biome_analysis:current=plains:dominant=plains:family=temperate:samples=4:diversity=2",
            biomes.statusCode()
        );
        assertEquals(
            "observation:resource_scan:total=5:ore=1:wood=2:crop=0:fluid=1:utility=1:dominant_resource=oak_log:dominant_category=wood",
            resources.statusCode()
        );
    }

    @Test
    void dangerWeatherStructureMobTerrainAndLightReportsStayStructured() {
        DangerLevelAssessment danger = DangerLevelAssessment.assess(4, 2, 3, true, 3.5D);
        WeatherForecastReport weather = WeatherForecastReport.analyze(new WeatherForecast.ForecastData("rain", "thunder", 120L, true));
        StructureDetectionReport structure = StructureDetectionReport.analyze(List.of("bell", "farmland", "oak_planks"));
        MobPopulationReport mobs = MobPopulationReport.analyze(
            List.of("zombie", "zombie", "skeleton", "cow"),
            List.of(new BlockPos(0, 64, 0), new BlockPos(1, 64, 1), new BlockPos(2, 64, 2), new BlockPos(48, 64, 48))
        );
        TerrainAnalysisReport terrain = TerrainAnalysisReport.analyze(List.of(64, 65, 68, 69, 72));
        LightLevelReport light = LightLevelReport.analyze(Map.of(
            new BlockPos(0, 64, 0), 3,
            new BlockPos(1, 64, 0), 5,
            new BlockPos(2, 64, 0), 8,
            new BlockPos(3, 64, 0), 10
        ));

        assertEquals(
            "observation:danger_assessment:level=critical:severity=100:hostiles=4:hazards=2:light=3:storm=true:nearest_hostile=3.5:action=retreat",
            danger.statusCode()
        );
        assertEquals(
            "observation:weather_forecast_report:current=rain:next=thunder:change_in=120:severity=100:shelter=true",
            weather.statusCode()
        );
        assertEquals(
            "observation:structure_detection:type=village:markers=2:confidence=65:landmark=bell",
            structure.statusCode()
        );
        assertEquals(
            "observation:mob_population:total=4:hostile=3:passive=1:hotspots=1:peak_chunk_density=3:dominant_mob=zombie",
            mobs.statusCode()
        );
        assertEquals(
            "observation:terrain_analysis:profile=uphill:min_y=64:max_y=72:relief=8:avg_slope=2",
            terrain.statusCode()
        );
        assertEquals(
            "observation:light_level:avg=7:darkest=3:dark_pct=50:spawnable=2:samples=4:risk=high",
            light.statusCode()
        );
    }

    @Test
    void observationSystemFormattersCombineStructuredSummaries() {
        String surroundings = ObservationSystem.formatSurroundingsDetails(
            EntityClassificationReport.analyze(List.of("zombie", "zombie", "cow")),
            ResourceScanReport.scan(List.of("iron_ore", "oak_log", "torch")),
            TerrainAnalysisReport.analyze(List.of(64, 64, 65, 66)),
            LightLevelReport.analyze(Map.of(new BlockPos(0, 64, 0), 4, new BlockPos(1, 64, 0), 8))
        );
        String biome = ObservationSystem.formatBiomeDetails(BiomeAnalysisReport.analyze(List.of("plains", "river", "plains")));
        String weather = ObservationSystem.formatTimeWeatherDetails(
            "night",
            WeatherForecastReport.analyze(new WeatherForecast.ForecastData("clear", "rain", 600L, false)),
            DangerLevelAssessment.assess(1, 0, 6, false, 10.0D),
            LightLevelReport.analyze(Map.of(new BlockPos(0, 64, 0), 6, new BlockPos(1, 64, 0), 7))
        );

        assertTrue(surroundings.contains("entity{total=3"), "Expected entity total=3 in: " + surroundings);
        assertTrue(surroundings.contains("dominant_group=hostile"), "Expected dominant_group=hostile in: " + surroundings);
        assertTrue(surroundings.contains("resource{total=3"), "Expected resource total=3 in: " + surroundings);
        assertEquals("current=plains,dominant=plains,family=temperate,diversity=2", biome);
        assertTrue(weather.contains("phase=night"));
        assertTrue(weather.contains("weather{current=clear,next=rain,change_in=600,shelter=false}"));
        assertTrue(weather.contains("danger{level=medium,severity=30,hostiles=1,hazards=0,action=monitor}"));
    }
}
